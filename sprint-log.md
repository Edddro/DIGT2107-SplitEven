# Sprint log

## Iteration 1.1 (initial vision and planning)

**Dates:** September 9 - 20, 2026

### Goals

- submit project vision document
- initial feature overview
- basic repo setup

### Results

- vision, problem statement, target users, project goals drafted
- repo skeleton has been created
- submitted vision PDF, copy available in `docs/deliverables/`

### Retrospective

Everything went according to plan. We will iterate on our plan in 1.2 once we receive instructor feedback.

## Iteration 1.2 (requirements and planning)

**Dates:** September 21 - October 11, 2026

### Goals

- detailed user stories, requirements, and use cases
- updated feature backlog and iteration plan
- initial prototype and architecture documentation

### Results

- 15 user stories, functional and non-functional requirements, and 8 use cases documented
- prototype scope, architecture, backlog, task estimates, and updated plan completed
- deliverable is ready for submission

### Retrospective

Everything went according to plan. We initially spent a lot of time going over story points and discussing our pespectives, but we eventually settled on a system that made it go smoother.

## Iteration 2.1 (testing and initial development)

**Dates:** October 19 - November 8, 2026

### Goals

- implement the prototype stories: create a group and add members, add an expense with an equal split, save and reload data, and show balances
- write and run unit tests that map back to the requirements
- deliver a working prototype with the requirement-to-test traceability matrix

### Results

- test cases TC-001 to TC-036 written, with coverage recorded for each requirement
- unit tests for groups, expenses, the equal split, save and reload, and balances passed; the manual tests were not run
- deliverable doc written

### Retrospective

The prototype unit tests passed. The messy part was coordinating.

1. PR reviews overlapped and we kept stepping on each other's feet. Too many of us were in the same files, so edits and reviews got in each other's way.
2. We underestimated how long the foundation would take. Setup ate more of the iteration than we planned, and the stories on top of it got squeezed.
3. Next time we want about 7 days of buffer at the end so reviews and fixes aren't right up against the deadline.
4. We're bumping required reviews to 2 out of 4, even though the team charter only said 1. One review wasn't catching enough before stuff landed.
5. Vacation plans need at least 2 weeks' notice so we can move work around before someone is out.

## Iteration 2.2 (documentation and prototype)

**Dates:** November 9 - November 29, 2026

### Goals

- custom and percentage splits, field errors, and recording a payment
- refine the stories and test cases
- iteration 2.2 documentation and prototype

### Results

- custom and percentage splits, field errors, and Settle Up merged
- new stories added, and the test cases refined
- documentation updated for the new stories and test cases

### Retrospective

Overall everything went well, but we ended up doing some work at the last minute because we were focusing on exams.

Don't:

- open pull requests the day they're due

Do:

- get each sprint done a week ahead
- have iteration 3.1 done by December 19, even though it is due January 3, so we can take Christmas break
