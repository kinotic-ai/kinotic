# Conversational onboarding (design mockups)

Design proposal for replacing the portal Quickstart with a conversation run by Kin, the User Specific
Experience agent. The goal is the shortest time to value: three questions, then the first build.

These are static mockups for review, not portal code. Each view is a standalone HTML page with a
screenshot beside it. Open `01-which-ai.html` in a browser and click through.

| Step | View | Page |
| --- | --- | --- |
| 0 | First sign-in intro: particles settle into the Kinotic mark, then the first question animates in | `01-which-ai.html` (first 6 seconds), `00-intro.png` |
| 1 | Which AI do you build with? Cards or a free-text answer, with dictation | `01-which-ai.html` |
| 1b | Branch for someone who already uses an AI tool | `01b-already-uses-ai.html` |
| 2 | What best describes your role? | `02-role.html` |
| 3 | What would you like to build? | `03-what-to-build.html` |
| 4 | Kin thinking, shown while the agent works on a reply | `04-thinking.html` |
| 5 | Builder: the conversation moves to a left panel and the running app previews on the right | `05-builder-split.html` |

## Design decisions

- The conversation is full screen during onboarding and splits once something has been built.
- The header shows only the logo and "Onboarding" until the builder view, which restores the organization crumb.
- Kin is marked by the gray Kinotic mark and plain text, without a name label or a bubble. The person's answers are in light mint (`#DBFBEF`).
- The answer box is a single line until the person types, then it grows.
- The intro uses the brand palette: black `#1F1F1F`, green `#28FEB4`, red `#EC1F52`, white.

## Open questions

- Does the role answer change the path, or only the wording and the suggested builds?
- Does this replace Quickstart for new organizations only, or for everyone?
- Dictation uses the browser's speech recognition where it exists and types a sample sentence where it does not. The portal needs a decision on what to use.

All names and data in the mockups are sample data.
