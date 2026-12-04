// @ts-check
// Note: type annotations allow type checking and IDEs autocompletion

const { themes } = require('prism-react-renderer');

/** @type {import('@docusaurus/types').Config} */
const config = {
  title: 'React Native Health Connect',
  tagline: 'Read and write Android health data from React Native.',
  url: 'https://matinzd.github.io',
  baseUrl: '/react-native-health-connect/',
  // GitHub Pages serves /page.html at /page, so no trailing slash avoids a redirect on every link.
  trailingSlash: false,
  onBrokenLinks: 'throw',
  markdown: {
    hooks: {
      onBrokenMarkdownLinks: 'warn',
    },
  },
  favicon: 'img/favicon.ico',
  projectName: 'react-native-health-connect',
  i18n: {
    defaultLocale: 'en',
    locales: ['en'],
  },
  organizationName: 'matinzd',
  stylesheets: [
    {
      href: 'https://fonts.googleapis.com/css2?family=Atkinson+Hyperlegible+Mono:wght@400;600&family=Atkinson+Hyperlegible+Next:ital,wght@0,400;0,600;0,700;1,400&family=Bricolage+Grotesque:opsz,wght@12..96,500..800&display=swap',
    },
  ],
  headTags: [
    {
      tagName: 'link',
      attributes: {
        rel: 'preconnect',
        href: 'https://fonts.gstatic.com',
        crossorigin: 'anonymous',
      },
    },
  ],
  presets: [
    [
      'classic',
      /** @type {import('@docusaurus/preset-classic').Options} */
      ({
        docs: {
          sidebarPath: require.resolve('./sidebars.js'),
          // The latest stable release is the default at /docs/. The docs in
          // docs/docs describe the unreleased version and live at /docs/next/.
          // scripts/version-docs.sh puts the newest version first in versions.json.
          lastVersion: require('./versions.json')[0],
          versions: {
            current: {
              label: 'Next',
              path: 'next',
              banner: 'unreleased',
              // Keep unreleased docs out of search results and the sitemap until release.
              noIndex: true,
            },
          },
          editUrl:
            'https://github.com/matinzd/react-native-health-connect/tree/main/docs',
        },
        blog: false,
        theme: {
          customCss: require.resolve('./src/css/custom.css'),
        },
      }),
    ],
  ],

  plugins: [
    [
      'docusaurus-plugin-llms',
      {
        // llms.txt, llms-full.txt and a .md copy of each page, for each docs version.
        // The latest release is at the site root; "Next" is under /next/.
        versions: 'auto',
        generateMarkdownFiles: true,
        excludeImports: true,
        removeDuplicateHeadings: true,
        includeOrder: [
          'intro.md',
          'get-started.md',
          'permissions.md',
          'background-tasks.md',
          'api/overview.md',
          'api/methods/*',
          'api/exceptions.md',
          'troubleshooting.md',
          'contributing.md',
        ],
        description:
          'Android-only React Native library for Health Connect. Read, write, aggregate and delete health records, request permissions, and sync changes.',
      },
    ],
  ],

  themeConfig:
    /** @type {import('@docusaurus/preset-classic').ThemeConfig} */
    ({
      image: 'img/social-card.png',
      metadata: [
        {
          name: 'keywords',
          content:
            'react native, health connect, android, health data, fitness, steps, heart rate, sleep, expo',
        },
        { name: 'twitter:card', content: 'summary_large_image' },
      ],
      colorMode: {
        respectPrefersColorScheme: true,
      },
      docs: {
        sidebar: {
          autoCollapseCategories: true,
        },
      },
      navbar: {
        title: 'Health Connect',
        logo: {
          alt: 'Health Connect logo',
          src: 'img/health_connect_logo.png',
        },
        items: [
          {
            type: 'doc',
            docId: 'get-started',
            position: 'left',
            label: 'Guide',
          },
          {
            type: 'doc',
            docId: 'api/overview',
            position: 'left',
            label: 'API',
          },
          {
            type: 'docsVersionDropdown',
            position: 'right',
          },
          {
            href: 'https://github.com/matinzd/react-native-health-connect',
            label: 'GitHub',
            position: 'right',
          },
          {
            href: 'https://www.npmjs.com/package/react-native-health-connect',
            label: 'npm',
            position: 'right',
          },
        ],
      },
      footer: {
        links: [
          {
            title: 'Docs',
            items: [
              { label: 'Get started', to: '/docs/get-started' },
              { label: 'Permissions', to: '/docs/permissions' },
              { label: 'Background tasks', to: '/docs/background-tasks' },
              { label: 'API reference', to: '/docs/api/overview' },
              { label: 'Troubleshooting', to: '/docs/troubleshooting' },
            ],
          },
          {
            title: 'Project',
            items: [
              {
                label: 'GitHub',
                href: 'https://github.com/matinzd/react-native-health-connect',
              },
              {
                label: 'npm',
                href: 'https://www.npmjs.com/package/react-native-health-connect',
              },
              {
                label: 'Releases',
                href: 'https://github.com/matinzd/react-native-health-connect/releases',
              },
              { label: 'llms.txt', href: 'pathname:///llms.txt' },
            ],
          },
          {
            title: 'Health Connect',
            items: [
              {
                label: 'Android developer guide',
                href: 'https://developer.android.com/health-and-fitness/guides/health-connect',
              },
              {
                label: 'Release notes',
                href: 'https://developer.android.com/jetpack/androidx/releases/health-connect',
              },
            ],
          },
        ],
        copyright: `MIT licensed. Made by Matin Zadeh Dolatabad.`,
      },
      prism: {
        theme: themes.github,
        darkTheme: themes.nightOwl,
        additionalLanguages: ['kotlin', 'groovy', 'bash', 'json', 'diff'],
      },
    }),
};

module.exports = config;
