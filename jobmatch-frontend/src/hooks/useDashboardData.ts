import { useEffect, useState } from 'react';
import axios from 'axios';
import { listJobs } from '../services/jobService';
import { listResumesByUser } from '../services/resumeService';
import { listMatchesByUser } from '../services/matchService';
import { getUserById } from '../services/userService';
import type { ApiErrorResponse } from '../types/common.types';
import type { DashboardDataState, DashboardHookResult } from '../types/dashboard.types';

const USER_ID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const configuredUserId = import.meta.env.VITE_DEV_USER_ID?.trim() || '';

function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError<ApiErrorResponse>(error)) {
    return error.response?.data?.message || error.message || 'Falha ao consultar a API.';
  }
  if (error instanceof Error) {
    return error.message;
  }
  return 'Falha ao consultar a API.';
}

function ensureList<T>(data: T[], resourceName: string): T[] {
  if (!Array.isArray(data)) {
    throw new Error(`Resposta inválida da API: esperava-se uma lista de ${resourceName}.`);
  }
  return data;
}

export default function useDashboardData(): DashboardHookResult {
  
  const [data, setData] = useState<DashboardDataState>({
    jobs: [],
    resumes: [],
    matches: [],
    user: null,
    jobsLoading: true,
    resumesLoading: true,
    matchesLoading: true,
    userLoading: true,
    jobsError: null,
    resumesError: null,
    matchesError: null,
    userError: null,
  });

  const hasValidUserId = USER_ID_PATTERN.test(configuredUserId);
  const userIdMessage = hasValidUserId
    ? null
    : configuredUserId
      ? 'VITE_DEV_USER_ID precisa conter um UUID válido de usuário.'
      : 'Configure VITE_DEV_USER_ID com o UUID de um usuário existente para carregar perfil, currículos e análises.';

  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;

    setData((current) => ({
      ...current,
      jobsLoading: true,
      jobsError: null,
      resumesLoading: hasValidUserId,
      resumesError: null,
      matchesLoading: hasValidUserId,
      matchesError: null,
      userLoading: hasValidUserId,
      userError: null,
    }));

    const update = (values: Partial<DashboardDataState>) => {
      if (!signal.aborted) {
        setData((current) => ({ ...current, ...values }));
      }
    };

    listJobs({}, { signal })
      .then((jobs) => update({ jobs: ensureList(jobs, 'vagas'), jobsLoading: false }))
      .catch((error: unknown) => {
        if (!signal.aborted) {
          update({ jobsLoading: false, jobsError: getErrorMessage(error) });
        }
      });

    if (hasValidUserId) {
      listResumesByUser(configuredUserId, { signal })
        .then((resumes) => update({ resumes: ensureList(resumes, 'currículos'), resumesLoading: false }))
        .catch((error: unknown) => {
          if (!signal.aborted) {
            update({ resumesLoading: false, resumesError: getErrorMessage(error) });
          }
        });

      listMatchesByUser(configuredUserId, { signal })
        .then((matches) => update({ matches: ensureList(matches, 'análises'), matchesLoading: false }))
        .catch((error: unknown) => {
          if (!signal.aborted) {
            update({ matchesLoading: false, matchesError: getErrorMessage(error) });
          }
        });

      getUserById(configuredUserId, { signal })
        .then((user) => update({ user, userLoading: false }))
        .catch((error: unknown) => {
          if (!signal.aborted) {
            update({ userLoading: false, userError: getErrorMessage(error) });
          }
        });
    } else {
      update({
        resumesLoading: false,
        matchesLoading: false,
        userLoading: false,
        resumes: [],
        matches: [],
        user: null,
      });
    }

    return () => controller.abort();
  }, [hasValidUserId]);

  return { ...data, hasValidUserId, userIdMessage };
}
