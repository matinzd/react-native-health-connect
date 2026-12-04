import * as React from 'react';
import { StyleSheet, Text, View } from 'react-native';
import {
  getGrantedPermissions,
  getSdkStatus,
  initialize,
  openHealthConnectDataManagement,
  openHealthConnectSettings,
  requestPermission,
  revokeAllPermissions,
  SdkAvailabilityStatus,
} from 'react-native-health-connect';
import { call, type Outcome } from '../call';
import {
  Body,
  Button,
  ButtonRow,
  Card,
  OutcomeView,
  Pill,
  Screen,
} from '../components/ui';
import { RECORD_TYPES } from '../samples/records';
import { space, type, useColors } from '../theme';

type PermissionRequest = Parameters<typeof requestPermission>[0][number];

const DATA_PERMISSIONS: PermissionRequest[] = RECORD_TYPES.flatMap(
  (recordType) => [
    { accessType: 'read', recordType },
    { accessType: 'write', recordType },
  ]
);

const SPECIAL_PERMISSIONS: { label: string; permission: PermissionRequest }[] =
  [
    {
      label: 'Write exercise route',
      permission: { accessType: 'write', recordType: 'ExerciseRoute' },
    },
    {
      label: 'Read in background',
      permission: {
        accessType: 'read',
        recordType: 'BackgroundAccessPermission',
      },
    },
    {
      label: 'Read history (older than 30 days)',
      permission: { accessType: 'read', recordType: 'ReadHealthDataHistory' },
    },
  ];

const SDK_STATUS_TEXT: Record<number, string> = {
  [SdkAvailabilityStatus.SDK_AVAILABLE]: 'Available',
  [SdkAvailabilityStatus.SDK_UNAVAILABLE]: 'Not available',
  [SdkAvailabilityStatus.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED]:
    'Provider update required',
};

type Granted = { accessType: string; recordType: string }[];

const key = (p: { accessType: string; recordType: string }) =>
  `${p.accessType}:${p.recordType}`;

export function StatusScreen() {
  const c = useColors();
  const [sdk, setSdk] = React.useState<Outcome>();
  const [init, setInit] = React.useState<Outcome>();
  const [granted, setGranted] = React.useState<Granted>([]);
  const [last, setLast] = React.useState<{ title: string; outcome: Outcome }>();
  const [busy, setBusy] = React.useState<string>();

  const run = async (title: string, fn: () => Promise<unknown> | unknown) => {
    setBusy(title);
    const outcome = await call(fn, 120_000);
    setLast({ title, outcome });
    setBusy(undefined);
    return outcome;
  };

  const refreshGranted = async () => {
    const outcome = await run('getGrantedPermissions', getGrantedPermissions);
    if (outcome.ok) setGranted(outcome.value as Granted);
  };

  const boot = async () => {
    setSdk(await call(() => getSdkStatus()));
    const initOutcome = await call(() => initialize());
    setInit(initOutcome);
    if (initOutcome.ok) await refreshGranted();
  };

  React.useEffect(() => {
    boot();
    // Run once on mount.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const grantedKeys = new Set(granted.map(key));
  const missing = DATA_PERMISSIONS.filter((p) => !grantedKeys.has(key(p)));
  const sdkStatus = sdk?.ok ? (sdk.value as number) : undefined;

  return (
    <Screen
      title="Status"
      subtitle="Check that Health Connect is ready and grant the permissions the other screens need."
      testID="screen-status"
    >
      <Card title="Health Connect">
        <Line label="SDK status">
          <Pill
            testID="status-sdk"
            status={
              sdkStatus === SdkAvailabilityStatus.SDK_AVAILABLE
                ? 'pass'
                : sdk
                ? 'fail'
                : 'idle'
            }
            label={
              sdk
                ? sdk.ok
                  ? `${
                      SDK_STATUS_TEXT[sdkStatus ?? -1] ?? 'Unknown'
                    } (${sdkStatus})`
                  : sdk.code
                : 'Checking'
            }
          />
        </Line>
        <Line label="Client">
          <Pill
            testID="status-initialized"
            status={init ? (init.ok ? 'pass' : 'fail') : 'idle'}
            label={
              init ? (init.ok ? 'Initialized' : init.code) : 'Not initialized'
            }
          />
        </Line>
        <ButtonRow>
          <Button
            label="Check again"
            variant="secondary"
            testID="status-refresh"
            onPress={boot}
          />
          <Button
            label="Initialize"
            variant="secondary"
            testID="status-initialize"
            busy={busy === 'initialize'}
            onPress={async () => setInit(await run('initialize', initialize))}
          />
        </ButtonRow>
      </Card>

      <Card title="Permissions">
        <Line label="Data permissions">
          <Pill
            testID="status-permission-count"
            status={missing.length === 0 ? 'pass' : 'unsupported'}
            label={`${DATA_PERMISSIONS.length - missing.length} of ${
              DATA_PERMISSIONS.length
            } granted`}
          />
        </Line>
        {missing.length > 0 && missing.length < DATA_PERMISSIONS.length ? (
          <Body muted>
            Missing:{' '}
            {missing.map((p) => `${p.recordType} (${p.accessType})`).join(', ')}
          </Body>
        ) : null}
        {SPECIAL_PERMISSIONS.map(({ label, permission }) => {
          const has = grantedKeys.has(key(permission));
          // Older library versions never report ReadHealthDataHistory from
          // getGrantedPermissions, so a missing entry is not proof it is denied.
          const unknown =
            !has && permission.recordType === 'ReadHealthDataHistory';
          return (
            <Line key={label} label={label}>
              <Pill
                status={unknown ? 'idle' : has ? 'pass' : 'unsupported'}
                label={
                  unknown ? 'Not reported' : has ? 'Granted' : 'Not granted'
                }
              />
            </Line>
          );
        })}
        <ButtonRow>
          <Button
            label="Request all"
            testID="status-request-all"
            busy={busy === 'requestPermission (all)'}
            onPress={async () => {
              await run('requestPermission (all)', () =>
                requestPermission([
                  ...DATA_PERMISSIONS,
                  ...SPECIAL_PERMISSIONS.map((s) => s.permission),
                ])
              );
              await refreshGranted();
            }}
          />
          <Button
            label="Request special only"
            variant="secondary"
            testID="status-request-special"
            onPress={async () => {
              await run('requestPermission (special)', () =>
                requestPermission(SPECIAL_PERMISSIONS.map((s) => s.permission))
              );
              await refreshGranted();
            }}
          />
          <Button
            label="Refresh"
            variant="secondary"
            testID="status-granted"
            onPress={refreshGranted}
          />
          <Button
            label="Revoke all"
            variant="danger"
            testID="status-revoke"
            onPress={() => run('revokeAllPermissions', revokeAllPermissions)}
          />
        </ButtonRow>
        <Text style={[type.caption, { color: c.inkMuted }]}>
          Revoking takes effect after the app restarts. Until then Health
          Connect still reports the old grants.
        </Text>
      </Card>

      <Card title="Open Health Connect">
        <ButtonRow>
          <Button
            label="Settings"
            variant="secondary"
            testID="status-open-settings"
            onPress={() =>
              run('openHealthConnectSettings', openHealthConnectSettings)
            }
          />
          <Button
            label="Data management"
            variant="secondary"
            testID="status-open-data"
            onPress={() =>
              run('openHealthConnectDataManagement', () =>
                openHealthConnectDataManagement()
              )
            }
          />
        </ButtonRow>
      </Card>

      {last ? (
        <Card>
          <OutcomeView
            title={last.title}
            outcome={last.outcome}
            testID="status-result"
          />
        </Card>
      ) : null}
    </Screen>
  );
}

function Line({
  label,
  children,
}: {
  label: string;
  children: React.ReactNode;
}) {
  const c = useColors();
  return (
    <View style={styles.line}>
      <Text style={[type.body, styles.flex, { color: c.ink }]}>{label}</Text>
      {children}
    </View>
  );
}

const styles = StyleSheet.create({
  line: { flexDirection: 'row', alignItems: 'center', gap: space.sm },
  flex: { flex: 1 },
});
