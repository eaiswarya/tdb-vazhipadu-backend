# demo-project

A demo repository for an AI-assisted development workflow built on Claude Code slash commands.

## Workflow

```
/analyze-question → /create-issue → /implement-issue <n> → /test-coverage → /raise-pr → /senior-review <pr> → /fix-comments <pr>
```

| Command | Purpose |
|---|---|
| `/analyze-question` | Understand a question and design a solution |
| `/create-issue` | Write GitHub issues with steps and acceptance criteria |
| `/implement-issue` | Code an issue on its own branch, with tests |
| `/test-coverage` | Raise line and branch coverage to at least 90% |
| `/raise-pr` | Run the build, push and open a PR |
| `/senior-review` | Review a PR like a senior developer (drafts only) |
| `/fix-comments` | Fix review comments and reply to each one |

## Conventions
- No direct commits to the default branch after setup; all work goes through PRs.
- Every PR links its issue (`Closes #n`) and passes the build with ≥ 90% line and branch coverage.
