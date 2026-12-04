import React, { useState } from 'react';
import Head from '@docusaurus/Head';
import Link from '@docusaurus/Link';
import useBaseUrl from '@docusaurus/useBaseUrl';
import Layout from '@theme/Layout';
import CodeBlock from '@theme/CodeBlock';

import styles from './index.module.css';

const INSTALL = 'npm install react-native-health-connect';

// Structured data so search engines know this page is about a software library.
const STRUCTURED_DATA = {
  '@context': 'https://schema.org',
  '@type': 'SoftwareSourceCode',
  'name': 'React Native Health Connect',
  'description':
    'Android-only React Native library for Health Connect. Read, write, aggregate and delete health records.',
  'codeRepository': 'https://github.com/matinzd/react-native-health-connect',
  'programmingLanguage': ['TypeScript', 'Kotlin'],
  'runtimePlatform': 'Android',
  'license': 'https://opensource.org/licenses/MIT',
};

const EXAMPLE = `import { readRecords } from 'react-native-health-connect';

const { records } = await readRecords('HeartRate', {
  timeRangeFilter: {
    operator: 'between',
    startTime: '2026-12-04T07:00:00Z',
    endTime: '2026-12-04T07:30:00Z',
  },
});

const bpm = records
  .flatMap((record) => record.samples)
  .map((sample) => sample.beatsPerMinute);`;

// One sample per minute of a 30-minute morning run.
const BPM = [
  64, 66, 71, 82, 96, 108, 117, 123, 127, 130, 132, 133, 135, 134, 136, 138,
  137, 139, 141, 140, 143, 146, 149, 152, 150, 147, 138, 124, 109, 96, 88,
];

const RECORD_GROUPS: [string, string[]][] = [
  [
    'Activity',
    [
      'ActiveCaloriesBurned',
      'CyclingPedalingCadence',
      'Distance',
      'ElevationGained',
      'ExerciseSession',
      'FloorsClimbed',
      'Power',
      'Speed',
      'Steps',
      'StepsCadence',
      'TotalCaloriesBurned',
      'WheelchairPushes',
    ],
  ],
  [
    'Vitals',
    [
      'BasalBodyTemperature',
      'BloodGlucose',
      'BloodPressure',
      'BodyTemperature',
      'HeartRate',
      'HeartRateVariabilityRmssd',
      'OxygenSaturation',
      'RespiratoryRate',
      'RestingHeartRate',
      'SkinTemperature',
    ],
  ],
  [
    'Body measurements',
    [
      'BasalMetabolicRate',
      'BodyFat',
      'BodyWaterMass',
      'BoneMass',
      'Height',
      'LeanBodyMass',
      'Weight',
    ],
  ],
  [
    'Cycle tracking',
    [
      'CervicalMucus',
      'IntermenstrualBleeding',
      'MenstruationFlow',
      'MenstruationPeriod',
      'OvulationTest',
      'SexualActivity',
    ],
  ],
  ['Nutrition', ['Hydration', 'Nutrition']],
  ['Sleep', ['SleepSession']],
  ['Wellness', ['MindfulnessSession']],
];

const RECORD_COUNT = RECORD_GROUPS.reduce(
  (n, [, types]) => n + types.length,
  0
);

const COMPATIBILITY = [
  ['6.x (next)', '0.89 or higher', 'None'],
  ['5.x', '0.76 or higher, New Architecture', 'Permission delegate'],
  ['4.x', '0.71 or higher', 'Permission delegate'],
];

function InstallCommand() {
  const [copied, setCopied] = useState(false);
  const copy = async () => {
    await navigator.clipboard.writeText(INSTALL);
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  };
  return (
    <div className={styles.install}>
      <code>
        <span className={styles.prompt}>$</span> {INSTALL}
      </code>
      <button type="button" onClick={copy} className={styles.copy}>
        {copied ? 'Copied' : 'Copy'}
      </button>
    </div>
  );
}

function HeartRateChart() {
  const width = 480;
  const height = 180;
  const pad = { top: 16, right: 12, bottom: 26, left: 34 };
  const min = 50;
  const max = 170;
  const x = (i: number) =>
    pad.left + (i / (BPM.length - 1)) * (width - pad.left - pad.right);
  const y = (v: number) =>
    pad.top + (1 - (v - min) / (max - min)) * (height - pad.top - pad.bottom);
  const points = BPM.map(
    (v, i) => `${x(i).toFixed(1)},${y(v).toFixed(1)}`
  ).join(' ');
  const peak = BPM.indexOf(Math.max(...BPM));

  return (
    <figure className={styles.chart}>
      <svg
        viewBox={`0 0 ${width} ${height}`}
        role="img"
        aria-label={`Heart rate from 07:00 to 07:30, rising from ${BPM[0]} to a peak of ${BPM[peak]} beats per minute`}
      >
        {[80, 120, 160].map((v) => (
          <g key={v}>
            <line
              x1={pad.left}
              x2={width - pad.right}
              y1={y(v)}
              y2={y(v)}
              className={styles.grid}
            />
            <text
              x={pad.left - 8}
              y={y(v) + 4}
              className={styles.axis}
              textAnchor="end"
            >
              {v}
            </text>
          </g>
        ))}
        {[
          [0, '07:00'],
          [15, '07:15'],
          [30, '07:30'],
        ].map(([i, label]) => (
          <text
            key={label}
            x={x(i as number)}
            y={height - 6}
            className={styles.axis}
            textAnchor={i === 0 ? 'start' : i === 30 ? 'end' : 'middle'}
          >
            {label}
          </text>
        ))}
        <polyline points={points} className={styles.trace} pathLength={1} />
        <circle cx={x(peak)} cy={y(BPM[peak])} r={4} className={styles.peak} />
        <text
          x={x(peak)}
          y={y(BPM[peak]) - 10}
          className={styles.peakLabel}
          textAnchor="middle"
        >
          {BPM[peak]} bpm
        </text>
      </svg>
      <figcaption>
        <code>bpm</code>: {BPM.length} samples, one per minute
      </figcaption>
    </figure>
  );
}

export default function Home(): React.ReactNode {
  return (
    <Layout
      title="Health Connect for React Native"
      description="Read and write Android health data from React Native with a typed wrapper around Health Connect."
    >
      <Head>
        <script type="application/ld+json">
          {JSON.stringify(STRUCTURED_DATA)}
        </script>
      </Head>
      <main className={styles.page}>
        <section className={styles.hero}>
          <div className={styles.heroCopy}>
            <img
              src={useBaseUrl('img/health_connect_logo.png')}
              alt=""
              className={styles.logo}
              width={56}
              height={56}
            />
            <h1 className={styles.title}>
              Health Connect for React&nbsp;Native
            </h1>
            <p className={styles.lede}>
              Read and write Android health data with a typed API. Ask for
              permissions, read and aggregate records, and sync what changed
              since your last read.
            </p>
            <InstallCommand />
            <div className={styles.actions}>
              <Link className={styles.primary} to="/docs/get-started">
                Get started
              </Link>
              <Link className={styles.secondary} to="/docs/api/overview">
                API reference
              </Link>
            </div>
          </div>
          <div className={styles.demo}>
            <CodeBlock language="ts" className={styles.code}>
              {EXAMPLE}
            </CodeBlock>
            <HeartRateChart />
          </div>
        </section>

        <section className={styles.section}>
          <div className={styles.sectionHead}>
            <h2>{RECORD_COUNT} record types</h2>
            <p>
              Read, write and delete every type below. Most types also support
              aggregation, for example total steps per day.{' '}
              <Link to="/docs/permissions">
                See the permissions for each type
              </Link>
              .
            </p>
          </div>
          <dl className={styles.records}>
            {RECORD_GROUPS.map(([group, types]) => (
              <div key={group} className={styles.group}>
                <dt>{group}</dt>
                <dd>
                  <ul>
                    {types.map((t) => (
                      <li key={t}>{t}</li>
                    ))}
                  </ul>
                </dd>
              </div>
            ))}
          </dl>
        </section>

        <section className={styles.section}>
          <div className={styles.sectionHead}>
            <h2>Pick your version</h2>
            <p>
              Android only. Health Connect needs Android 8.0 (API 26) or higher,
              and it is built into Android 14 and later.
            </p>
          </div>
          <table className={styles.compat}>
            <thead>
              <tr>
                <th>Library</th>
                <th>React Native</th>
                <th>
                  <code>MainActivity</code> setup
                </th>
              </tr>
            </thead>
            <tbody>
              {COMPATIBILITY.map(([lib, rn, setup]) => (
                <tr key={lib}>
                  <td>{lib}</td>
                  <td>{rn}</td>
                  <td>{setup}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      </main>
    </Layout>
  );
}
