import { HttpErrorResponse } from '@angular/common/http';

/** An API failure ready to show: one sentence, plus a message per field. */
export interface ApiError {
  code: string;
  message: string;
  fields: Record<string, string>;
}

export function toApiError(failure: unknown): ApiError {
  const body = failure instanceof HttpErrorResponse ? failure.error : null;
  if (!body?.code) {
    // No contract error: the API is down or something between us and it failed.
    return {
      code: 'UNREACHABLE',
      message: 'The server cannot be reached. Nothing you typed was lost; try again in a moment.',
      fields: {},
    };
  }
  const errors: { field: string; message: string }[] = body.errors ?? [];
  return {
    code: body.code,
    message: errors.length ? 'Check the marked fields and try again.' : body.detail,
    fields: Object.fromEntries(errors.map((e) => [e.field, e.message])),
  };
}
