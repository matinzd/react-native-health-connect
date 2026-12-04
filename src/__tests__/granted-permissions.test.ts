import type { getGrantedPermissions } from '../index';

type GrantedPermission = Awaited<
  ReturnType<typeof getGrantedPermissions>
>[number];

// The type assertions in this file run in `yarn typecheck`.
describe('getGrantedPermissions types', () => {
  it('includes the special permissions native returns (PermissionUtils.kt)', () => {
    const granted: GrantedPermission[] = [
      { accessType: 'read', recordType: 'Steps' },
      { accessType: 'write', recordType: 'ExerciseRoute' },
      { accessType: 'read', recordType: 'BackgroundAccessPermission' },
      { accessType: 'read', recordType: 'ReadHealthDataHistory' },
    ];
    expect(granted).toHaveLength(4);
  });
});
