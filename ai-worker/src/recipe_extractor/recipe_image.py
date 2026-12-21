"""레시피를 캡처한 이미지를 읽어 초안을 만든다."""

from __future__ import annotations

import json
import re
import urllib.error
import urllib.request
from typing import Any

from recipe_extractor.errors import RecipeExtractionError, RecipeRelevanceError

_PROMPT = """이 이미지는 사용자가 캡처한 레시피다. 이미지에 실제로 적힌 내용만 옮겨 JSON으로만 출력한다.
적혀 있지 않은 재료나 단계를 만들지 않는다. 레시피가 아니면 ingredients와 steps를 빈 배열로 둔다.
출력 스키마:
{"title":"요리 제목","description":"한 문장 소개","servings":null,"estimated_cooking_time_minutes":null,
"ingredients":[{"name":"재료명","amount":"계량 또는 null"}],"steps":[{"order":1,"description":"조리 단계"}]}"""


def generate_recipe_draft_from_image(image_base64: str, model: str, url: str) -> dict[str, Any]:
    """이미지를 멀티모달 모델에 보내고 앱이 쓰는 초안 형태로 돌려준다."""

    payload = {
        "model": model,
        "prompt": _PROMPT,
        "images": [image_base64],
        "stream": False,
        "format": "json",
        "options": {"temperature": 0},
    }
    try:
        request = urllib.request.Request(
            url,
            data=json.dumps(payload).encode("utf-8"),
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        with urllib.request.urlopen(request, timeout=110) as response:
            data = json.loads(response.read().decode("utf-8"))
        parsed = json.loads(data["response"])
    except (urllib.error.URLError, TimeoutError, KeyError, ValueError) as error:
        raise RecipeExtractionError(str(error)) from error

    return to_draft(parsed)


def to_draft(parsed: Any) -> dict[str, Any]:
    """모델 응답은 형태가 일정하지 않으므로 필요한 값만 타입을 맞춰 꺼낸다."""

    if not isinstance(parsed, dict):
        raise RecipeExtractionError("model response is not an object")

    ingredients = [
        {"name": _text(item.get("name")), "amount": _text(item.get("amount")) or None}
        for item in _objects(parsed.get("ingredients"))
        if _text(item.get("name"))
    ]
    steps = [
        _text(item.get("description"))
        for item in _objects(parsed.get("steps"))
        if _text(item.get("description"))
    ]
    if not ingredients and not steps:
        raise RecipeRelevanceError("no recipe found in image")

    return {
        "title": _text(parsed.get("title"))[:120],
        "description": _text(parsed.get("description")) or None,
        "servings": _number(parsed.get("servings")),
        "estimated_cooking_time_minutes": _number(parsed.get("estimated_cooking_time_minutes")),
        "ingredients": ingredients,
        "steps": [{"order": index + 1, "description": text} for index, text in enumerate(steps)],
    }


def _objects(value: Any) -> list[dict[str, Any]]:
    return [item for item in value if isinstance(item, dict)] if isinstance(value, list) else []


def _text(value: Any) -> str:
    return str(value).strip() if isinstance(value, (str, int, float)) else ""


def _number(value: Any) -> int | None:
    """'2인분'처럼 단위가 붙어 와도 앞의 숫자를 쓴다."""

    match = re.search(r"\d+", _text(value))
    return int(match.group()) if match and int(match.group()) > 0 else None


if __name__ == "__main__":
    draft = to_draft({"title": "t", "servings": "2인분", "ingredients": [{"name": "밥"}, "x"], "steps": [{"description": "볶는다"}]})
    assert draft["servings"] == 2 and draft["ingredients"] == [{"name": "밥", "amount": None}]
    assert draft["steps"] == [{"order": 1, "description": "볶는다"}]
    try:
        to_draft({"ingredients": [], "steps": []})
    except RecipeRelevanceError:
        print("ok")
    else:
        raise AssertionError("empty recipe accepted")
