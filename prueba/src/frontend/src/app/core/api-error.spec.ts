import { HttpErrorResponse } from '@angular/common/http';
import { toApiError } from './api-error';

describe('toApiError', () => {
  it('shows the sentence of a business error', () => {
    const error = toApiError(
      new HttpErrorResponse({ status: 409, error: { code: 'QUOTE_EXPIRED', detail: 'This quote expired.' } }),
    );
    expect(error).toEqual({ code: 'QUOTE_EXPIRED', message: 'This quote expired.', fields: {} });
  });

  it('separates the messages of each field', () => {
    const error = toApiError(
      new HttpErrorResponse({
        status: 400,
        error: { code: 'VALIDATION_FAILED', detail: 'x', errors: [{ field: 'reason', message: 'is required' }] },
      }),
    );
    expect(error.fields).toEqual({ reason: 'is required' });
  });

  it.each([null, 'Error occurred while trying to proxy', new ProgressEvent('error')])(
    'explains an answer that is not from the API',
    (body) => {
      expect(toApiError(new HttpErrorResponse({ status: 504, error: body })).code).toBe('UNREACHABLE');
    },
  );
});
