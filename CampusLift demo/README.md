# CampusLift

A student ride-sharing desktop app built with **Java + Java Swing only**.
Students can offer rides, find rides, request seats, and manage requests.
All data is stored in plain `.txt` files (no database, no external libraries).

## Requirements
- JDK 17 or newer (tested with JDK 21)

## Project layout
```
CampusLift/
├── src/
│   ├── Main.java                 starts the app
│   ├── model/                    User, Ride, RideRequest (plain data classes)
│   ├── storage/FileManager.java  reads / writes the .txt files
│   ├── service/RideService.java  rules: seats, requests, cancel, complete, history
│   ├── ui/                       MainFrame + one panel per page + UIHelper (colours, buttons, tables)
│   └── utils/Validation.java     phone, date, time, seats, fare checks
├── data/
│   ├── users.txt                 student profiles (2 sample students included)
│   ├── rides.txt                 offered rides
│   ├── requests.txt              join requests
│   └── history.txt               completed / cancelled rides
└── README.md
```

## How to run

**The program must start with the project folder (the one containing `data/`) as its working directory.**
If the `data` folder or any file in it is missing, the app creates it automatically.

### IntelliJ IDEA
1. File > Open > choose the `CampusLift` folder.
2. Right-click `src` > Mark Directory as > Sources Root.
3. Open `src/Main.java` and press the green Run button.
   (Run > Edit Configurations: the "Working directory" should be the `CampusLift` folder, which is the default.)

### Eclipse
1. File > New > Java Project, untick "Use default location", and choose the `CampusLift` folder
   (Eclipse treats `src` as the source folder).
2. Right-click `Main.java` > Run As > Java Application.

### Command line
From inside the `CampusLift` folder:

Windows (PowerShell / cmd):
```
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
java -cp out Main
```
macOS / Linux:
```
mkdir -p out
javac -d out $(find src -name "*.java")
java -cp out Main
```

## Using the app
CampusLift has no login. The sidebar shows which student is using the app.
Press **Switch Student** to change student or create a new one. This lets one computer
play both roles (driver and passenger) during a demo.

Quick demo (about 2 minutes):
1. As **Rahim Uddin**: *Offer a Ride* > fill the form (date like `2026-12-05`, time like `08:30`) > Publish.
2. Press **Switch Student** > choose **Nusrat Jahan**.
3. *Find Rides* > search by destination or date > select the ride > **Request to Join**.
4. Switch back to Rahim > *My Rides* > select the ride > **Accept** the request. The seat count drops by one.
5. Press **Mark Completed**. The ride now appears in *History* for both students.
6. Close and reopen the app: everything is still there.

## Pages
| Page | What it does |
|------|--------------|
| Dashboard | Welcome, available rides, your active requests, requests waiting for your answer, quick buttons |
| Find Rides | List of upcoming active rides, search by destination, filter by date, request a seat |
| Offer a Ride | Publish a ride (or edit one, started from My Rides) |
| My Rides | *Rides I Offer*: edit, cancel, mark completed, accept / reject requests. *Rides I Joined*: status filter, cancel a request |
| Profile | Edit name, department, phone and email (the student ID is fixed) |
| History | Completed and cancelled rides of the current student |

## Rules built into the app
- A ride can be requested only if it is active, has free seats, has not departed, is not your own,
  and you have no live request for it already.
- Accepting a request uses one seat. When seats reach 0 the ride shows **Full** and cannot be requested.
- A passenger cancelling an accepted request gives the seat back.
- Editing a ride recalculates free seats; you cannot set fewer seats than already accepted passengers.
- Cancelling a ride cancels all its pending and accepted requests.
- Completing a ride completes accepted requests and cancels pending ones.
- Completed and cancelled rides are written to `history.txt`.
- Validation: empty fields, phone (7-15 digits), real dates (`yyyy-MM-dd`), times (`HH:mm`),
  seats (1 to 8), fares (0 or more), start and destination must differ, departure must be in the future.

## Data file format
One record per line, fields separated by `|`. The first line of each file is a `#` comment that
names the columns. Example line from `rides.txt`:
```
1|2026001|Rahim Uddin|01711000001|Campus Gate|Dhanmondi 27|2026-12-05|08:30|3|2|60.00|Small bag only|ACTIVE
```
Damaged or empty lines are skipped, and a `|` typed by a user is stored as `/` so it cannot break a record.
You can delete the contents of `rides.txt`, `requests.txt` and `history.txt` (keep the first line or not)
to reset the app.

## Notes
- Run only one copy of the app at a time, because each copy keeps the data in memory and saves after every change.
- Statuses: rides are *Active / Completed / Cancelled*; requests are *Pending / Accepted / Rejected / Cancelled / Completed*.
