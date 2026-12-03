// Runs one library call and turns the result into data the UI can show.
// Every call has a timeout because some native paths never settle the promise
// (for example deleteRecordsByUuids with an unknown record type).

export type Outcome =
  | { ok: true; value: unknown; ms: number }
  | { ok: false; code: string; message: string; ms: number };

export const TIMEOUT_CODE = 'NO_RESPONSE';
const TIMEOUT_MS = 10_000;

// Native rejections carry the code from ExceptionsUtils.kt in `error.code`.
// Errors thrown in JS (for example insertRecords([])) have no code.
export function errorCode(error: unknown): string {
  const code = (error as { code?: unknown } | null)?.code;
  return typeof code === 'string' ? code : 'JS_ERROR';
}

export function errorMessage(error: unknown): string {
  return error instanceof Error ? error.message : String(error);
}

export async function call(
  fn: () => Promise<unknown> | unknown,
  timeoutMs = TIMEOUT_MS
): Promise<Outcome> {
  const started = Date.now();
  let timer: ReturnType<typeof setTimeout> | undefined;
  const timeout = new Promise<never>((_, reject) => {
    timer = setTimeout(
      () =>
        reject(
          Object.assign(new Error(`No response after ${timeoutMs / 1000} s.`), {
            code: TIMEOUT_CODE,
          })
        ),
      timeoutMs
    );
  });
  try {
    // fn() runs inside the try so a synchronous throw is caught too.
    const value = await Promise.race([Promise.resolve().then(fn), timeout]);
    return { ok: true, value, ms: Date.now() - started };
  } catch (error) {
    return {
      ok: false,
      code: errorCode(error),
      message: errorMessage(error),
      ms: Date.now() - started,
    };
  } finally {
    clearTimeout(timer);
  }
}

export function outcomeJson(outcome: Outcome): unknown {
  return outcome.ok
    ? outcome.value ?? '(resolved with no value)'
    : { code: outcome.code, message: outcome.message };
}
