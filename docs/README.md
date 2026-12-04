# Website

This website is built using [Docusaurus 2](https://docusaurus.io/), a modern static website generator.

### Installation

```
$ yarn
```

### Local Development

```
$ yarn start
```

This command starts a local development server and opens up a browser window. Most changes are reflected live without having to restart the server.

### Build

```
$ yarn build
```

This command generates static content into the `build` directory and can be served using any static contents hosting service.

### Versions

`docs/` describes the unreleased version and is served at `/docs/next/`. Released versions live in `versioned_docs/`, and the first entry in `versions.json` is the default at `/docs/`.

After each stable release, the Version Docs workflow (`.github/workflows/docs-version.yml`) runs `scripts/version-docs.sh <tag>` and opens a PR. The script copies `docs/docs` at the release tag to `versioned_docs/version-<major>.x`, so a minor or patch release refreshes the snapshot and a new major version becomes the default. To redo a snapshot, run the workflow by hand or run the script locally:

```
$ scripts/version-docs.sh v6.0.0
```

A fix that is also true for an older version must be made in its `versioned_docs/version-<name>/` folder too.

### Deployment

Using SSH:

```
$ USE_SSH=true yarn deploy
```

Not using SSH:

```
$ GIT_USER=<Your GitHub username> yarn deploy
```

If you are using GitHub pages for hosting, this command is a convenient way to build the website and push to the `gh-pages` branch.
