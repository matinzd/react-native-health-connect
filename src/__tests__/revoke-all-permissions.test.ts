import type { revokeAllPermissions } from '../index';

type Equals<A, B> = (<T>() => T extends A ? 1 : 2) extends <T>() => T extends B
  ? 1
  : 2
  ? true
  : false;

// The type assertions in this file run in `yarn typecheck`.
describe('revokeAllPermissions types', () => {
  it('resolves void, as documented and as the codegen spec declares', () => {
    const resolvesVoid: Equals<
      Awaited<ReturnType<typeof revokeAllPermissions>>,
      void
    > = true;
    expect(resolvesVoid).toBe(true);
  });
});
