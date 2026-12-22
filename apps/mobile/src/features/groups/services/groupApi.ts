import { apiRequest } from '../../auth/services/apiRequest';

export type GroupSummary = { id: number; name: string; memberCount: number };

export type GroupRecipe = {
  recipeId: number;
  title: string;
  cookingTimeMinutes: number | null;
  visibility: 'PUBLIC' | 'PRIVATE';
  addedByNickname: string;
  canRemove: boolean;
};

export type GroupDetail = {
  id: number;
  name: string;
  inviteCode: string;
  members: { userId: number; nickname: string }[];
  recipes: { content: GroupRecipe[]; last: boolean };
};

export const fetchGroups = () => apiRequest<GroupSummary[]>('/api/v1/groups');
export const createGroup = (name: string) => apiRequest<number>('/api/v1/groups', 'POST', { name });
export const joinGroup = (code: string) => apiRequest<number>('/api/v1/groups/join', 'POST', { code });
export const fetchGroup = (id: string, page: number) => apiRequest<GroupDetail>(`/api/v1/groups/${id}?page=${page}`);
export const addToGroup = (groupId: number, recipeId: string) =>
  apiRequest<void>(`/api/v1/groups/${groupId}/recipes/${recipeId}`, 'POST');
export const removeFromGroup = (groupId: number, recipeId: number) =>
  apiRequest<void>(`/api/v1/groups/${groupId}/recipes/${recipeId}`, 'DELETE');
export const leaveGroup = (id: number) => apiRequest<void>(`/api/v1/groups/${id}/members/me`, 'DELETE');
