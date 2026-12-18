# SplitEven (DIGT 2107)

Desktop expense-sharing app for roommates, trip groups, and small clubs. Users can log expenses, split them (evenly or unevenly), track who owes whom, and settle.

**Team:** Adam Bridges, Edward Drobnis, Francis Kafieh, Claire Bhagat

### Requirements

(todo once project is setup)

## Local data

The app stores CSV files in `.spliteven` inside the current user's home directory
by default. For example, on Windows this is `C:\Users\<name>\.spliteven`.
Keeping app data outside the repository avoids accidentally committing personal
data.

To use a different folder while reviewing or testing, set the Java system
property `spliteven.dataDir` to that folder in the run configuration.

Expenses can be split equally, by amount, or by percentage. Custom amounts must
add up to the expense total; percentages must add up to 100. Percentage shares
are rounded to whole cents, with leftover cents assigned to the largest
fractional shares (ties follow the selected member order).

The expense CSV stores each member's resulting share in cents. Older CSV files
without share amounts still load as equal splits.

Select a group and choose **Summary** to see spending for an inclusive start
and end date. Category totals use full expense amounts; member totals use each
person's saved share, not the amount they paid. Payments are not expenses and
are excluded. Members without a share in the period are shown as $0.00.

Select a group and open Payment History to edit or delete a recorded payment.
Edits follow the same validation as new payments, with the original payment
excluded when calculating the amount owed. Deletion requires confirmation.
Balances are recalculated after either change. Payments involving a removed
member remain in the history and cannot be edited or deleted.

## Running tests

Run the unit tests from the project directory with `sh mvnw clean test`. On
Windows, use `.\mvnw.cmd clean test` in PowerShell.

## Repository layout

```
README.md
src/
├── main/java/       # app code
└── test/java/       # unit tests
docs/
├── deliverables/    # Submitted PDFs
├── requirements/    # Requirements and test tracking
├── testing/         # Test documentation
└── design/          # Diagrams and illustrations
sprint-log.md        # Iteration goals, results, retrospectives
```