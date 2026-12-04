import {
  aggregateGroupByDuration,
  aggregateGroupByPeriod,
  aggregateRecord,
  type AggregateResultRecordType,
  type RecordType,
} from 'react-native-health-connect';
import type { TimeRangeFilter } from './samples/records';

// The aggregate functions only accept aggregable types in TS. The app also
// calls them with the other types to show that the native side rejects them
// with AGGREGATION_NOT_SUPPORTED, so this is the one place with a cast.
const asAggregable = (t: RecordType) => t as AggregateResultRecordType;

export const aggregate = (recordType: RecordType, filter: TimeRangeFilter) =>
  aggregateRecord({
    recordType: asAggregable(recordType),
    timeRangeFilter: filter,
  });

export const groupByDuration = (
  recordType: RecordType,
  filter: TimeRangeFilter
) =>
  aggregateGroupByDuration({
    recordType: asAggregable(recordType),
    timeRangeFilter: filter,
    timeRangeSlicer: { duration: 'DAYS', length: 1 },
  });

export const groupByPeriod = (
  recordType: RecordType,
  filter: TimeRangeFilter
) =>
  aggregateGroupByPeriod({
    recordType: asAggregable(recordType),
    timeRangeFilter: filter,
    timeRangeSlicer: { period: 'DAYS', length: 1 },
  });
