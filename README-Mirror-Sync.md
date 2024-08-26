## Process of syncing mirror repo with Conductor OSS

---

### Glossary for [branches in mirror](https://stash.air-watch.com/projects/DPA/repos/mirror.conductor/browse):

- **Remote-Main**: [This branch](https://github.com/euc-data/mirror.conductor/tree/remote-main) is 1:1 replica of [OSS Conductor](https://github.com/conductor-oss/conductor). It is periodically synced with OSS Conductor by means of a [bamboo job](https://bamboo.air-watch.com/chain/viewChain.action?planKey=ADP-CONDUCTORMIRRORUPDATE) ([source code is located here](https://github.com/euc-data/bamboo-specs/blob/master/bamboo-specs/src/main/resources/conductor-mirror-update.sh)).
- **Develop**: [This branch](https://github.com/euc-data/mirror.conductor/tree/develop) is sum of Conductor OSS code and GO specific changes. This branch is long-lived and created from [remote-main](https://github.com/euc-data/mirror.conductor/tree/remote-main) and any GO specific changes are merged into this branch by means of PRs. This branch is supposed to be periodically synced/rebased with [remote-main](https://github.com/euc-data/mirror.conductor/tree/remote-main) to get latest and greatest changes of Conductor OSS.

### Process of syncing `develop` from `remote-main`
- Create a branch from [remote-main](https://github.com/euc-data/mirror.conductor/tree/remote-main) and checkout the branch in local.
- Rebase the branch from [develop](https://github.com/euc-data/mirror.conductor/tree/develop) by executing command `git rebase origin/develop`
- Resolve any conflict. We shouldn't see any conflict unless `develop` had changes done by us and if same files have been changed in latest code from `remote-main/OSS`. One can see the diff of GO specific changes done in mirror by comparing `develop` with `remote-main` (e.g. [see this](https://github.com/euc-data/mirror.conductor/compare/remote-main...develop)).
- Push the local change by executing command `git push --force`.
- Create PR against `develop` from the branch.

### Process of contributing GO specific features/code into `develop`
- At times, we might need to write code that can't be contributed back into Conductor OSS.
- Those changes are only made into `develop` by means of PR. Those changes are never merged into `remote-main`.
- Before creating any feature branch from `develop` one must first make sure that `develop` has the latest changes from `remote-main` (follow section `process of syncing develop from remote-main`)
- Once `develop` is successfully synced with `remote-main`, create a feature branch from `develop` and create PR against `develop` once feature development is done.