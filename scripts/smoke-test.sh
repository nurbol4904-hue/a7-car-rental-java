#!/bin/sh
set -eu

test_dir=$(mktemp -d)
trap 'rm -rf "$test_dir"' EXIT
data="$test_dir/rentals.tsv"

java -cp out rental.ui.ConsoleApp "$data" > "$test_dir/booking" <<'INPUT'
9
2
bad-date
2
2026-12-01
2026-12-03
3
1
Demo Customer
2026-12-01
2026-12-03
3
1
Second Customer
2026-12-02
2026-12-04
2
2026-12-02
2026-12-03
2
2026-12-03
2026-12-05
2
2026-12-05
2026-12-05
0
INPUT

grep -Fq 'Choose a number from 0 to 6.' "$test_dir/booking"
grep -Fq 'Enter a valid date using YYYY-MM-DD.' "$test_dir/booking"
grep -Fq 'Toyota Camry (Car) - 12000 KZT/day' "$test_dir/booking"
grep -Fq 'Rental #1 created. Base cost: 24000 KZT' "$test_dir/booking"
grep -Fq 'This vehicle is booked for those dates.' "$test_dir/booking"
grep -Fq 'Planned return date must be after pickup.' "$test_dir/booking"
[ "$(grep -Fc 'Toyota Camry (Car) - 12000 KZT/day' "$test_dir/booking")" -eq 2 ]

java -cp out rental.ui.ConsoleApp "$data" > "$test_dir/return" <<'INPUT'
5
4
1
2026-11-30
4
1
2026-12-06
4
1
2026-12-07
0
INPUT
grep -Fq 'Rental #1 | vehicle #1 | Demo Customer' "$test_dir/return"
grep -Fq 'Return date cannot precede pickup.' "$test_dir/return"
grep -Fq 'Rental #1 closed. Late fee: 54000 KZT. Total: 78000 KZT' "$test_dir/return"
grep -Fq 'This rental is already closed.' "$test_dir/return"

java -cp out rental.ui.ConsoleApp "$data" > "$test_dir/report" <<'INPUT'
5
6
0
INPUT
grep -Fq 'No open rentals.' "$test_dir/report"
grep -Fq 'Closed rental revenue: 78000 KZT' "$test_dir/report"

printf 'bad header\n' > "$test_dir/bad.tsv"
if java -cp out rental.ui.ConsoleApp "$test_dir/bad.tsv" > "$test_dir/bad" 2>&1; then
    echo 'Expected a startup error for a corrupt file.'
    exit 1
fi
grep -Fq 'Invalid rental file header' "$test_dir/bad"

data="$test_dir/conflict.tsv"
java -cp out rental.ui.ConsoleApp "$data" > "$test_dir/conflict" <<'INPUT'
3
1
First Customer
2026-12-01
2026-12-03
3
1
Next Customer
2026-12-03
2026-12-05
3
1
Later Customer
2026-12-05
2026-12-07
4
1
2026-12-05
0
INPUT
grep -Fq 'Warning: late return overlaps rental #2 (2026-12-03 to 2026-12-05).' "$test_dir/conflict"
if grep -Fq 'Warning: late return overlaps rental #3' "$test_dir/conflict"; then
    echo 'A return on the next pickup date should not overlap that booking.'
    exit 1
fi
printf '5\n0\n' | java -cp out rental.ui.ConsoleApp "$data" > "$test_dir/conflict-report"
grep -Fq 'Rental #2 | vehicle #1 | Next Customer | 2026-12-03 to 2026-12-05 | Late return conflict' "$test_dir/conflict-report"

java --class-path out tests/RentalFileLockTest.java "$test_dir"
echo 'A7 console smoke test passed.'

javac --release 17 -encoding UTF-8 -Xlint:all -Werror -cp out -d out tests/DesktopWorkflowTest.java
java -Djava.awt.headless=true -cp out rental.ui.DesktopWorkflowTest "$test_dir"
