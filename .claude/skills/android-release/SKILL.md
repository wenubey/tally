---
name: android-release
description: Ship a new version of this Android app to Google Play through the tag-driven release pipeline. Use when the user asks to release, ship, publish, tag or "push a new version" to the Play Store, or asks what would go into the next release. Checks that main is green, proposes the next semantic version and player-facing release notes, tags and pushes after confirmation, then watches the upload to the internal track and explains the production approval step.
---

# Android release

This repo releases by **pushing an annotated version tag**. `.github/workflows/release.yml` then:

1. runs the unit tests,
2. builds a signed bundle with `versionName` taken from the tag (`v1.2.3` → `1.2.3`) and
   `versionCode = major*10000 + minor*100 + patch` (`1.2.3` → `10203`),
3. uploads it (plus the R8 mapping) to Play's **internal** track with Gradle Play Publisher,
4. creates a GitHub release whose notes are the tag message,
5. pauses the `production` job until the owner approves it in the `production` environment.

Your job is steps 0–4 below. Pushing a tag uploads to the user's Play account, so it always needs
the user's explicit go-ahead for that specific version.

## 0. Preconditions — stop and report if any fails

```bash
git status --porcelain            # must be empty
git rev-parse --abbrev-ref HEAD   # must be main
git fetch --tags origin && git status -sb | head -1   # must not be behind origin/main
gh run list --workflow ci.yml --branch main --limit 1 --json headSha,conclusion,url
```

- The latest CI run must be for `git rev-parse HEAD` and `conclusion` must be `success`.
  If it is still running, wait for it; if it failed, do not release — hand the run to the
  `ci-doctor` agent instead.
- The secrets `PLAY_SERVICE_ACCOUNT_JSON`, `UPLOAD_KEYSTORE_BASE64`, `UPLOAD_STORE_PASSWORD` and
  `UPLOAD_KEY_PASSWORD` must exist (`gh secret list`). Never print or echo their values.

## 1. Work out what is being released

```bash
last=$(git describe --tags --abbrev=0 --match 'v[0-9]*.[0-9]*.[0-9]*')
git log "$last"..HEAD --format='%h %s'
```

If there are no commits since the last tag, there is nothing to release — say so and stop.

Propose the next version from the commit subjects (conventional commits):

| Commits since last tag | Bump |
|---|---|
| any `feat:` | minor (`1.0.1` → `1.1.0`) |
| only `fix:`, `perf:`, `refactor:` that users can notice | patch (`1.0.1` → `1.0.2`) |
| only `ci:`, `docs:`, `test:`, `build:`, `chore:` | nothing user-facing — ask whether a release is wanted at all |

`minor` and `patch` must stay below 100 (versionCode formula). The new versionCode must be
greater than every code already on Play; the tag order guarantees this as long as versions only go up.

## 2. Draft release notes for players

- Plain English, written for people who play games, not for developers: what they can now do
  or what got better. No commit hashes, class names, "refactor", "CI" or "lint".
- One to three short sentences, **at most 500 characters** (Play's limit; the workflow truncates).
- Example: `Hold + or − to keep counting, and tap any round to fix a score.`

Show the user: version, versionCode, the commit list, and the notes. **Ask for confirmation.**
Apply any edits they make.

## 3. Tag and push (only after the user says yes)

```bash
git tag -a "vX.Y.Z" -m "<release notes>"
git push origin "vX.Y.Z"
```

Never move, delete or re-push an existing tag; a released version is immutable. If something
went wrong after the push, fix forward with the next patch version.

## 4. Watch the upload and report

```bash
run=$(gh run list --workflow release.yml --limit 1 --json databaseId,headBranch --jq '.[0].databaseId')
```

Poll until the job named `Build and upload to internal testing` has a conclusion (the run as a
whole stays `waiting` on the production approval, so don't wait for the whole run):

```bash
gh run view "$run" --json jobs --jq '.jobs[] | .name + " → " + .status + "/" + (.conclusion // "-")'
```

- **Success:** confirm from the job log that Play accepted it — look for
  `Updating [completed] release (…:[<versionCode>]) in track 'internal'`:
  ```bash
  job=$(gh run view "$run" --json jobs --jq '.jobs[]|select(.name|startswith("Build and upload")).databaseId')
  gh api "repos/{owner}/{repo}/actions/jobs/$job/logs" | grep "in track 'internal'"
  ```
  Then report the GitHub release URL (`gh release view vX.Y.Z --json url`) and tell the user how to
  promote: open the run page → **Review deployments** → `production` → **Approve and deploy**.
  Google reviews the update before players get it.
- **Failure:** do not retry blindly. Hand the run ID to the `ci-doctor` agent, then report its
  diagnosis to the user.

Do not approve the production deployment yourself unless the user explicitly asks you to for
this release. If they do:

```bash
env_id=$(gh api "repos/{owner}/{repo}/actions/runs/$run/pending_deployments" --jq '.[0].environment.id')
gh api -X POST "repos/{owner}/{repo}/actions/runs/$run/pending_deployments" \
  -F "environment_ids[]=$env_id" -f state=approved -f comment="Approved by the owner"
```
