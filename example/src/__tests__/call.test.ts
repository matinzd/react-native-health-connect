import { call, TIMEOUT_CODE } from '../call';

it('returns the native error code from a rejection', async () => {
  const outcome = await call(() =>
    Promise.reject(
      Object.assign(new Error('nope'), { code: 'PERMISSION_ERROR' })
    )
  );
  expect(outcome).toMatchObject({ ok: false, code: 'PERMISSION_ERROR' });
});

it('catches a synchronous throw as JS_ERROR', async () => {
  const outcome = await call(() => {
    throw new Error('thrown in JS');
  });
  expect(outcome).toMatchObject({ ok: false, code: 'JS_ERROR' });
});

it('reports a promise that never settles', async () => {
  const outcome = await call(() => new Promise(() => {}), 20);
  expect(outcome).toMatchObject({ ok: false, code: TIMEOUT_CODE });
});
