import { apiRequest } from '../../auth/services/apiRequest';
import { ReportReason } from '../../recipes/services/moderationApi';

export type CommentType = 'REVIEW' | 'COMMENT' | 'QUESTION';

export type RecipeComment = {
  id: number;
  userId: number;
  nickname: string;
  type: CommentType;
  rating: number | null;
  content: string;
  mine: boolean;
  byAuthor: boolean;
  createdAt: string;
};

export type CommentList = {
  averageRating: number | null;
  reviewCount: number;
  myReview: RecipeComment | null;
  comments: { content: RecipeComment[]; last: boolean };
};

export type CommentInput = { type: CommentType; rating: number | null; content: string };

export const fetchComments = (recipeId: string, page: number) =>
  apiRequest<CommentList>(`/api/v1/recipes/${recipeId}/comments?page=${page}`);
export const createComment = (recipeId: string, input: CommentInput) =>
  apiRequest<void>(`/api/v1/recipes/${recipeId}/comments`, 'POST', input);
export const updateComment = (id: number, input: CommentInput) => apiRequest<void>(`/api/v1/comments/${id}`, 'PUT', input);
export const deleteComment = (id: number) => apiRequest<void>(`/api/v1/comments/${id}`, 'DELETE');
export const reportComment = (id: number, reason: ReportReason) =>
  apiRequest<void>(`/api/v1/comments/${id}/report`, 'POST', { reason });
