import {
  ActivityIntensityType,
  BloodPressureBodyPosition,
  BloodPressureMeasurementLocation,
  CervicalMucusAppearance,
  CervicalMucusSensation,
  DeviceType,
  ExercisePhase,
  ExerciseSegmentType,
  ExerciseType,
  MealType,
  MenstruationFlow,
  MindfulnessSessionType,
  OvulationTestResult,
  ProtectionUsed,
  RecordingMethod,
  RelationToMeal,
  SkinTemperatureMeasurementLocation,
  SleepStageType,
  SpecimenSource,
  TemperatureMeasurementLocation,
  Vo2MaxMeasurementMethod,
  type AggregateResultRecordType,
  type HealthConnectRecord,
  type Metadata,
  type ReadRecordsOptions,
  type RecordType,
} from 'react-native-health-connect';

// TimeRangeFilter is not exported from the package root.
export type TimeRangeFilter = ReadRecordsOptions['timeRangeFilter'];

export type Category =
  | 'Activity'
  | 'Body'
  | 'Cycle tracking'
  | 'Nutrition'
  | 'Sleep'
  | 'Vitals'
  | 'Wellness';

export const CATEGORIES: Category[] = [
  'Activity',
  'Body',
  'Cycle tracking',
  'Nutrition',
  'Sleep',
  'Vitals',
  'Wellness',
];

type RecordOf<T extends RecordType> = Extract<
  HealthConnectRecord,
  { recordType: T }
>;

// Times every sample uses. All of them are in the past, and every sub-sample
// (heart rate samples, sleep stages, route points) stays inside the interval.
type Clock = { start: Date; end: Date; at: (minutes: number) => string };

type Entry<T extends RecordType> = {
  category: Category;
  sample: (clock: Clock) => RecordOf<T>;
};

const metadata = (): Metadata => ({
  clientRecordId: `example-${Date.now()}-${Math.random()
    .toString(16)
    .slice(2)}`,
  recordingMethod: RecordingMethod.RECORDING_METHOD_MANUAL_ENTRY,
  device: {
    manufacturer: 'Google',
    model: 'Pixel 7a',
    type: DeviceType.TYPE_PHONE,
  },
});

const interval = ({ start, end }: Clock) => ({
  startTime: start.toISOString(),
  endTime: end.toISOString(),
  metadata: metadata(),
});

const instant = ({ end }: Clock) => ({
  time: end.toISOString(),
  metadata: metadata(),
});

// One entry per member of the RecordType union. The mapped type makes
// `yarn typecheck` fail when the union gains or loses a type, and each sample
// is checked against that type's record interface.
export const RECORDS: { [T in RecordType]: Entry<T> } = {
  // Activity
  ActiveCaloriesBurned: {
    category: 'Activity',
    sample: (c) => ({
      recordType: 'ActiveCaloriesBurned',
      energy: { value: 312, unit: 'kilocalories' },
      ...interval(c),
    }),
  },
  ActivityIntensity: {
    category: 'Activity',
    sample: (c) => ({
      recordType: 'ActivityIntensity',
      activityIntensityType: ActivityIntensityType.VIGOROUS,
      ...interval(c),
    }),
  },
  CyclingPedalingCadence: {
    category: 'Activity',
    sample: (c) => ({
      recordType: 'CyclingPedalingCadence',
      samples: [
        { time: c.at(5), revolutionsPerMinute: 82 },
        { time: c.at(20), revolutionsPerMinute: 91 },
        { time: c.at(40), revolutionsPerMinute: 87 },
      ],
      ...interval(c),
    }),
  },
  Distance: {
    category: 'Activity',
    sample: (c) => ({
      recordType: 'Distance',
      distance: { value: 5.2, unit: 'kilometers' },
      ...interval(c),
    }),
  },
  ElevationGained: {
    category: 'Activity',
    sample: (c) => ({
      recordType: 'ElevationGained',
      elevation: { value: 48, unit: 'meters' },
      ...interval(c),
    }),
  },
  ExerciseSession: {
    category: 'Activity',
    sample: (c) => ({
      recordType: 'ExerciseSession',
      exerciseType: ExerciseType.RUNNING,
      title: 'Morning run',
      notes: 'Inserted by the example app',
      laps: [
        {
          startTime: c.at(0),
          endTime: c.at(30),
          length: { value: 2600, unit: 'meters' },
        },
      ],
      segments: [
        {
          startTime: c.at(0),
          endTime: c.at(30),
          segmentType: ExerciseSegmentType.RUNNING,
          repetitions: 0,
        },
      ],
      exerciseRoute: {
        route: Array.from({ length: 12 }, (_, i) => ({
          time: c.at(i * 5),
          latitude: 52.3702 + i * 0.0009,
          longitude: 4.8952 + i * 0.0011,
          altitude: { value: 2 + i * 0.5, unit: 'meters' as const },
          horizontalAccuracy: { value: 4, unit: 'meters' as const },
          verticalAccuracy: { value: 6, unit: 'meters' as const },
        })),
      },
      ...interval(c),
    }),
  },
  FloorsClimbed: {
    category: 'Activity',
    sample: (c) => ({ recordType: 'FloorsClimbed', floors: 6, ...interval(c) }),
  },
  PlannedExerciseSession: {
    category: 'Activity',
    sample: (c) => ({
      recordType: 'PlannedExerciseSession',
      exerciseType: ExerciseType.RUNNING,
      title: 'Intervals',
      notes: 'Inserted by the example app',
      blocks: [
        {
          repetitions: 4,
          steps: [
            {
              exerciseType: ExerciseType.RUNNING,
              exercisePhase: ExercisePhase.ACTIVE,
              completionGoal: {
                type: 'distance',
                distance: { value: 400, unit: 'meters' },
              },
              performanceTargets: [
                { type: 'heartRate', minHeartRate: 150, maxHeartRate: 170 },
              ],
            },
            {
              exerciseType: ExerciseType.RUNNING,
              exercisePhase: ExercisePhase.REST,
              completionGoal: { type: 'duration', duration: { inSeconds: 90 } },
            },
          ],
        },
      ],
      ...interval(c),
    }),
  },
  Power: {
    category: 'Activity',
    sample: (c) => ({
      recordType: 'Power',
      samples: [
        { time: c.at(5), power: { value: 180, unit: 'watts' } },
        { time: c.at(25), power: { value: 215, unit: 'watts' } },
      ],
      ...interval(c),
    }),
  },
  Speed: {
    category: 'Activity',
    sample: (c) => ({
      recordType: 'Speed',
      samples: [
        { time: c.at(5), speed: { value: 2.9, unit: 'metersPerSecond' } },
        { time: c.at(25), speed: { value: 3.3, unit: 'metersPerSecond' } },
      ],
      ...interval(c),
    }),
  },
  Steps: {
    category: 'Activity',
    sample: (c) => ({ recordType: 'Steps', count: 4280, ...interval(c) }),
  },
  StepsCadence: {
    category: 'Activity',
    sample: (c) => ({
      recordType: 'StepsCadence',
      samples: [
        { time: c.at(5), rate: 152 },
        { time: c.at(25), rate: 164 },
      ],
      ...interval(c),
    }),
  },
  TotalCaloriesBurned: {
    category: 'Activity',
    sample: (c) => ({
      recordType: 'TotalCaloriesBurned',
      energy: { value: 540, unit: 'kilocalories' },
      ...interval(c),
    }),
  },
  Vo2Max: {
    category: 'Activity',
    sample: (c) => ({
      recordType: 'Vo2Max',
      vo2MillilitersPerMinuteKilogram: 46.5,
      measurementMethod: Vo2MaxMeasurementMethod.COOPER_TEST,
      ...instant(c),
    }),
  },
  WheelchairPushes: {
    category: 'Activity',
    sample: (c) => ({
      recordType: 'WheelchairPushes',
      count: 320,
      ...interval(c),
    }),
  },

  // Body
  BasalMetabolicRate: {
    category: 'Body',
    sample: (c) => ({
      recordType: 'BasalMetabolicRate',
      basalMetabolicRate: { value: 1650, unit: 'kilocaloriesPerDay' },
      ...instant(c),
    }),
  },
  BodyFat: {
    category: 'Body',
    sample: (c) => ({ recordType: 'BodyFat', percentage: 18.4, ...instant(c) }),
  },
  BodyWaterMass: {
    category: 'Body',
    sample: (c) => ({
      recordType: 'BodyWaterMass',
      mass: { value: 41.2, unit: 'kilograms' },
      ...instant(c),
    }),
  },
  BoneMass: {
    category: 'Body',
    sample: (c) => ({
      recordType: 'BoneMass',
      mass: { value: 3.1, unit: 'kilograms' },
      ...instant(c),
    }),
  },
  Height: {
    category: 'Body',
    sample: (c) => ({
      recordType: 'Height',
      height: { value: 1.78, unit: 'meters' },
      ...instant(c),
    }),
  },
  LeanBodyMass: {
    category: 'Body',
    sample: (c) => ({
      recordType: 'LeanBodyMass',
      mass: { value: 59.8, unit: 'kilograms' },
      ...instant(c),
    }),
  },
  Weight: {
    category: 'Body',
    sample: (c) => ({
      recordType: 'Weight',
      weight: { value: 72.4, unit: 'kilograms' },
      ...instant(c),
    }),
  },

  // Cycle tracking
  CervicalMucus: {
    category: 'Cycle tracking',
    sample: (c) => ({
      recordType: 'CervicalMucus',
      appearance: CervicalMucusAppearance.CREAMY,
      sensation: CervicalMucusSensation.MEDIUM,
      ...instant(c),
    }),
  },
  IntermenstrualBleeding: {
    category: 'Cycle tracking',
    sample: (c) => ({ recordType: 'IntermenstrualBleeding', ...instant(c) }),
  },
  MenstruationFlow: {
    category: 'Cycle tracking',
    sample: (c) => ({
      recordType: 'MenstruationFlow',
      flow: MenstruationFlow.MEDIUM,
      ...instant(c),
    }),
  },
  MenstruationPeriod: {
    category: 'Cycle tracking',
    sample: (c) => ({
      recordType: 'MenstruationPeriod',
      ...interval(c),
    }),
  },
  OvulationTest: {
    category: 'Cycle tracking',
    sample: (c) => ({
      recordType: 'OvulationTest',
      result: OvulationTestResult.HIGH,
      ...instant(c),
    }),
  },
  SexualActivity: {
    category: 'Cycle tracking',
    sample: (c) => ({
      recordType: 'SexualActivity',
      protectionUsed: ProtectionUsed.PROTECTED,
      ...instant(c),
    }),
  },

  // Nutrition
  Hydration: {
    category: 'Nutrition',
    sample: (c) => ({
      recordType: 'Hydration',
      volume: { value: 0.5, unit: 'liters' },
      ...interval(c),
    }),
  },
  Nutrition: {
    category: 'Nutrition',
    sample: (c) => ({
      recordType: 'Nutrition',
      name: 'Oatmeal with banana',
      mealType: MealType.BREAKFAST,
      energy: { value: 380, unit: 'kilocalories' },
      protein: { value: 12, unit: 'grams' },
      totalCarbohydrate: { value: 64, unit: 'grams' },
      totalFat: { value: 7, unit: 'grams' },
      transFat: { value: 0.5, unit: 'grams' },
      unsaturatedFat: { value: 4, unit: 'grams' },
      sugar: { value: 18, unit: 'grams' },
      dietaryFiber: { value: 8, unit: 'grams' },
      potassium: { value: 0.6, unit: 'grams' },
      ...interval(c),
    }),
  },

  // Sleep
  SleepSession: {
    category: 'Sleep',
    sample: (c) => ({
      recordType: 'SleepSession',
      title: 'Afternoon nap',
      notes: 'Inserted by the example app',
      stages: [
        { startTime: c.at(0), endTime: c.at(10), stage: SleepStageType.LIGHT },
        { startTime: c.at(10), endTime: c.at(35), stage: SleepStageType.DEEP },
        { startTime: c.at(35), endTime: c.at(55), stage: SleepStageType.REM },
      ],
      ...interval(c),
    }),
  },

  // Vitals
  BasalBodyTemperature: {
    category: 'Vitals',
    sample: (c) => ({
      recordType: 'BasalBodyTemperature',
      temperature: { value: 36.5, unit: 'celsius' },
      measurementLocation: TemperatureMeasurementLocation.MOUTH,
      ...instant(c),
    }),
  },
  BloodGlucose: {
    category: 'Vitals',
    sample: (c) => ({
      recordType: 'BloodGlucose',
      level: { value: 5.4, unit: 'millimolesPerLiter' },
      specimenSource: SpecimenSource.CAPILLARY_BLOOD,
      mealType: MealType.LUNCH,
      relationToMeal: RelationToMeal.AFTER_MEAL,
      ...instant(c),
    }),
  },
  BloodPressure: {
    category: 'Vitals',
    sample: (c) => ({
      recordType: 'BloodPressure',
      systolic: { value: 118, unit: 'millimetersOfMercury' },
      diastolic: { value: 76, unit: 'millimetersOfMercury' },
      bodyPosition: BloodPressureBodyPosition.SITTING_DOWN,
      measurementLocation: BloodPressureMeasurementLocation.LEFT_UPPER_ARM,
      ...instant(c),
    }),
  },
  BodyTemperature: {
    category: 'Vitals',
    sample: (c) => ({
      recordType: 'BodyTemperature',
      temperature: { value: 36.8, unit: 'celsius' },
      measurementLocation: TemperatureMeasurementLocation.FOREHEAD,
      ...instant(c),
    }),
  },
  HeartRate: {
    category: 'Vitals',
    sample: (c) => ({
      recordType: 'HeartRate',
      samples: [0, 10, 20, 30, 40, 50].map((m, i) => ({
        time: c.at(m),
        beatsPerMinute: [72, 96, 128, 141, 133, 104][i] ?? 80,
      })),
      ...interval(c),
    }),
  },
  HeartRateVariabilityRmssd: {
    category: 'Vitals',
    sample: (c) => ({
      recordType: 'HeartRateVariabilityRmssd',
      heartRateVariabilityMillis: 42.7,
      ...instant(c),
    }),
  },
  OxygenSaturation: {
    category: 'Vitals',
    sample: (c) => ({
      recordType: 'OxygenSaturation',
      percentage: 97,
      ...instant(c),
    }),
  },
  RespiratoryRate: {
    category: 'Vitals',
    sample: (c) => ({ recordType: 'RespiratoryRate', rate: 15, ...instant(c) }),
  },
  RestingHeartRate: {
    category: 'Vitals',
    sample: (c) => ({
      recordType: 'RestingHeartRate',
      beatsPerMinute: 58,
      ...instant(c),
    }),
  },
  SkinTemperature: {
    category: 'Vitals',
    sample: (c) => ({
      recordType: 'SkinTemperature',
      baseline: { value: 33.4, unit: 'celsius' },
      deltas: [
        { time: c.at(5), delta: { value: 0.2, unit: 'celsius' } },
        { time: c.at(30), delta: { value: -0.1, unit: 'celsius' } },
      ],
      measurementLocation: SkinTemperatureMeasurementLocation.WRIST,
      ...interval(c),
    }),
  },

  // Wellness
  MindfulnessSession: {
    category: 'Wellness',
    sample: (c) => ({
      recordType: 'MindfulnessSession',
      mindfulnessSessionType: MindfulnessSessionType.BREATHING,
      title: 'Box breathing',
      notes: 'Inserted by the example app',
      ...interval(c),
    }),
  },
};

export const RECORD_TYPES = Object.keys(RECORDS) as RecordType[];

// Types that support aggregation, mirrored from AggregateResultRecordType.
// The mapped type fails typecheck if this list drifts from the union.
const AGGREGABLE: { [T in AggregateResultRecordType]: true } = {
  ActiveCaloriesBurned: true,
  ActivityIntensity: true,
  BasalMetabolicRate: true,
  BloodPressure: true,
  CyclingPedalingCadence: true,
  Distance: true,
  ElevationGained: true,
  ExerciseSession: true,
  FloorsClimbed: true,
  HeartRate: true,
  Height: true,
  Hydration: true,
  Nutrition: true,
  Power: true,
  RestingHeartRate: true,
  SkinTemperature: true,
  SleepSession: true,
  Speed: true,
  Steps: true,
  StepsCadence: true,
  TotalCaloriesBurned: true,
  Weight: true,
  WheelchairPushes: true,
};

export function isAggregable(t: RecordType): t is AggregateResultRecordType {
  return t in AGGREGABLE;
}

// A fresh clock: a one-hour interval that ended 30 minutes ago.
export function makeClock(): Clock {
  const end = new Date(Date.now() - 30 * 60_000);
  end.setMilliseconds(0);
  const start = new Date(end.getTime() - 60 * 60_000);
  return {
    start,
    end,
    at: (minutes) => new Date(start.getTime() + minutes * 60_000).toISOString(),
  };
}

export function makeSample<T extends RecordType>(
  recordType: T,
  clock = makeClock()
): RecordOf<T> {
  return RECORDS[recordType].sample(clock);
}

// A filter that covers exactly one inserted sample, with a minute of slack.
// startTime and endTime come first: a record that has them is an interval
// record, even if it also has a `time` field.
export function windowFor(record: HealthConnectRecord): TimeRangeFilter {
  const pad = 60_000;
  const [from, to] =
    'startTime' in record
      ? [record.startTime, record.endTime]
      : [record.time, record.time];
  return {
    operator: 'between',
    startTime: new Date(Date.parse(from) - pad).toISOString(),
    endTime: new Date(Date.parse(to) + pad).toISOString(),
  };
}

export function lastDays(days: number): TimeRangeFilter {
  const end = new Date();
  return {
    operator: 'between',
    startTime: new Date(end.getTime() - days * 86_400_000).toISOString(),
    endTime: end.toISOString(),
  };
}
