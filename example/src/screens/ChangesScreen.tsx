import * as React from 'react';
import { StyleSheet, Text, View } from 'react-native';
import {
  deleteRecordsByUuids,
  getChanges,
  insertRecords,
  type GetChangesResults,
  type RecordType,
} from 'react-native-health-connect';
import { call, type Outcome } from '../call';
import {
  Body,
  Button,
  ButtonRow,
  Card,
  OutcomeView,
  Screen,
} from '../components/ui';
import { makeSample } from '../samples/records';
import { space, type, useColors } from '../theme';

const TYPES: RecordType[] = ['Steps', 'Weight'];

export function ChangesScreen() {
  const c = useColors();
  const [token, setToken] = React.useState<string>();
  const [ids, setIds] = React.useState<{ type: RecordType; id: string }[]>([]);
  const [changes, setChanges] = React.useState<GetChangesResults>();
  const [last, setLast] = React.useState<{ title: string; outcome: Outcome }>();
  const [pending, setPending] = React.useState<string>();

  const run = async (key: string, title: string, fn: () => unknown) => {
    setPending(key);
    const outcome = await call(fn);
    setLast({ title, outcome });
    setPending(undefined);
    return outcome;
  };

  // getChanges without a token creates one and returns no changes.
  const getToken = async () => {
    const o = await run('token', 'getChanges (new token)', () =>
      getChanges({ recordTypes: TYPES })
    );
    if (o.ok) {
      setToken((o.value as GetChangesResults).nextChangesToken);
      setChanges(undefined);
    }
  };

  const insert = () =>
    run('insert', 'insertRecords (Steps, Weight)', async () => {
      const added: { type: RecordType; id: string }[] = [];
      for (const t of TYPES) {
        const [id] = await insertRecords([makeSample(t)]);
        if (id) added.push({ type: t, id });
      }
      setIds((all) => [...all, ...added]);
      return added;
    });

  const remove = () =>
    run('delete', 'deleteRecordsByUuids', async () => {
      for (const t of TYPES) {
        const forType = ids.filter((i) => i.type === t).map((i) => i.id);
        if (forType.length) await deleteRecordsByUuids(t, forType, []);
      }
      setIds([]);
    });

  const fetch = async () => {
    const o = await run('fetch', 'getChanges (with token)', () =>
      getChanges({ changesToken: token })
    );
    if (o.ok) {
      const result = o.value as GetChangesResults;
      setChanges(result);
      setToken(result.nextChangesToken);
    }
  };

  return (
    <Screen
      title="Changes"
      subtitle="Follow the changes feed for Steps and Weight. Get a token, change some data, then fetch what changed since the token."
      testID="screen-changes"
    >
      <Card title="Changes feed">
        <Body muted>
          {token ? `Token: ${token.slice(0, 24)}…` : 'No token yet.'}
        </Body>
        <ButtonRow>
          <Button
            label="Get token"
            testID="changes-token"
            busy={pending === 'token'}
            onPress={getToken}
          />
          <Button
            label="Insert Steps and Weight"
            variant="secondary"
            testID="changes-insert"
            busy={pending === 'insert'}
            onPress={insert}
          />
          <Button
            label={`Delete inserted (${ids.length})`}
            variant="secondary"
            testID="changes-delete"
            disabled={ids.length === 0}
            busy={pending === 'delete'}
            onPress={remove}
          />
          <Button
            label="Fetch changes"
            testID="changes-fetch"
            disabled={!token}
            busy={pending === 'fetch'}
            onPress={fetch}
          />
        </ButtonRow>
      </Card>

      {changes ? (
        <Card title="Changes since the token" style={styles.list}>
          <Text
            testID="changes-summary"
            style={[type.label, { color: c.inkMuted }]}
          >
            {`${changes.upsertionChanges.length} upserted, ${
              changes.deletionChanges.length
            } deleted${changes.hasMore ? ', more pending' : ''}${
              changes.changesTokenExpired ? ', token expired' : ''
            }`}
          </Text>
          {changes.upsertionChanges.map(({ record }, i) => (
            <ChangeRow
              key={`u${i}`}
              kind="Upserted"
              recordType={record.recordType}
              id={record.metadata?.id}
            />
          ))}
          {changes.deletionChanges.map(({ recordId }, i) => (
            <ChangeRow key={`d${i}`} kind="Deleted" id={recordId} />
          ))}
        </Card>
      ) : null}

      {last ? (
        <Card>
          <OutcomeView
            title={last.title}
            outcome={last.outcome}
            testID="changes-result"
          />
        </Card>
      ) : null}
    </Screen>
  );
}

function ChangeRow({
  kind,
  recordType,
  id,
}: {
  kind: string;
  recordType?: string;
  id?: string;
}) {
  const c = useColors();
  return (
    <View style={[styles.row, { borderColor: c.line }]}>
      <Text style={[type.label, styles.kind, { color: c.ink }]}>{kind}</Text>
      <Text style={[type.body, styles.type, { color: c.ink }]}>
        {/* Deletions only carry an id; the record type is not reported. */}
        {recordType ?? 'Type not reported'}
      </Text>
      <Text
        numberOfLines={1}
        style={[type.mono, styles.id, { color: c.inkMuted }]}
      >
        {id}
      </Text>
    </View>
  );
}

const styles = StyleSheet.create({
  list: { gap: 0 },
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: space.sm,
    paddingVertical: space.sm,
    borderTopWidth: StyleSheet.hairlineWidth,
  },
  kind: { width: 72 },
  type: { width: 110 },
  id: { flex: 1 },
});
