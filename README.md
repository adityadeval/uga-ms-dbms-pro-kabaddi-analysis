# Pro Kabaddi League Analysis (MySQL, Java, JDBC, pandas)

***Pro Kabaddi League Analysis*** is a database project on seven seasons (2014 to 2019) of India's professional kabaddi league. Raw match exports are cleaned and normalised with pandas, loaded into a MySQL schema of eight tables, and queried from a Java web application that shows each analysis as a table in the browser.

- **Course:** CSCI 6370 Database Management, University of Georgia (UGA), Spring 2023 (term project), part of my M.S. in Computer Science
- **Stack:** Python (pandas, Jupyter), MySQL 8, Java 17, JDBC (MySQL Connector/J), Jakarta Servlet and JSP on Jetty (Gretty plugin), Gradle
- **Team:** three people
- **Data:** [Pro Kabaddi seasons 1 to 7 on Kaggle](https://www.kaggle.com/datasets/sripaadsrinivasan/prokabadiseassion17stats): 603 matches, 12 teams, 518 players, 19 venues, 14,719 player-per-match records

## Features

- **Data preparation** (`normalize_data.ipynb`): turns four raw exports (matches, teams, players, events) into eight normalised tables:
  - keeps the seven league seasons and drops other series,
  - unifies team names and short names that differ between seasons,
  - splits the venue text into venue name and city, and links each venue to its home team,
  - reads the winner out of the result text and maps it to a team id (a tie is stored as team 0),
  - renames the nested statistics columns to plain column names.
- **Database creation** (`create_database.py`): creates the `pkl` schema with primary and foreign keys and loads the eight CSV files of `Final_Dataset/`.
- **Web application:** five analytic queries, one button each, with the result in a modal table.

## Screenshots

Results below come from the eight tables of `Final_Dataset/`.

| | |
|---|---|
| ![Start page](docs/screenshots/01-home.png)<br>Start page: one button per query | ![Query 1](docs/screenshots/02-query-1-raid-success.png)<br>Query 1: raid success rate of the ten most active raiders |
| ![Query 3](docs/screenshots/03-query-3-win-by-venue.png)<br>Query 3: win percentage at home, at neutral venues and away | ![Query 4](docs/screenshots/04-query-4-toss.png)<br>Query 4: win rate with and without winning the toss |
| ![Query 5](docs/screenshots/05-query-5-tackle-success.png)<br>Query 5: tackle success rate of the ten most active defenders | |

## The queries

| # | Question | How the SQL answers it |
|---|---|---|
| 1 | How successful are the ten players who attempted the most raids? | A subquery ranks players by total raids and keeps ten; the outer query returns successful raids as a percentage of all raids. |
| 2 | How did scoring change from season to season? | Average and highest raid points, tackle points and total score of a team in a match, grouped by season. |
| 3 | Does the venue matter? Win percentage of each team at home, at neutral venues and away. | The two team rows of each match are joined with each other, the venue is classified through its home team, and conditional counts give matches played and won for each case. |
| 4 | Does the toss matter? Win rate of each team when it won the toss and when it did not. | Conditional counts on the toss winner and the match winner, grouped by team. |
| 5 | How successful are the ten players who attempted the most tackles? | Same shape as query 1, on tackles. |

## Architecture

```mermaid
flowchart LR
    K["Kaggle exports<br/>matches, teams, players, events"] --> N["normalize_data.ipynb<br/>pandas: clean and normalise"]
    N --> F["Final_Dataset/<br/>eight CSV files"]
    F --> P["create_database.py<br/>schema and inserts"]
    P --> M[("MySQL<br/>pkl database")]
    B["Browser<br/>index.jsp"] -- "POST /dbms/ (query = Query N)" --> S["IndexServlet"]
    S --> Q["ProjectQueries<br/>the five SQL statements"]
    S --> C["DBConnector<br/>JDBC"]
    C --> M
    S -- "columns and rows" --> B
```

### Schema

```mermaid
erDiagram
    SEASON ||--o{ MATCH : "has"
    VENUE ||--o{ MATCH : "hosts"
    TEAM ||--o{ VENUE : "home team of"
    MATCH ||--|{ TEAM_MATCH_STATS : "has"
    TEAM ||--o{ TEAM_MATCH_STATS : "plays"
    MATCH ||--o{ PLAYER_MATCH_STATS : "has"
    PLAYER ||--o{ PLAYER_MATCH_STATS : "plays"
    SEASON ||--o{ SEASON_HAS_TEAMS_HAS_PLAYERS : "roster"
    TEAM ||--o{ SEASON_HAS_TEAMS_HAS_PLAYERS : "roster"
    PLAYER ||--o{ SEASON_HAS_TEAMS_HAS_PLAYERS : "roster"
    SEASON {
        int season_id PK
        string season_name
        int year
    }
    TEAM {
        int team_id PK
        string team_name
        string short_name
    }
    VENUE {
        int venue_id PK
        string venue_name
        string venue_city
        int team_id FK
    }
    MATCH {
        int match_id PK
        date date
        int toss_winner_id
        int match_winner_id
        int season_id FK
        int venue_id FK
    }
    PLAYER {
        int player_id PK
        string player_name
    }
    TEAM_MATCH_STATS {
        int team_id PK
        int match_id PK
        int score
        int total_raid_points
        int total_tackle_points
    }
    PLAYER_MATCH_STATS {
        int player_id PK
        int match_id PK
        int player_total_number_of_raids
        int player_successful_raids
        int player_total_number_of_tackles
        int player_successful_tackles
    }
    SEASON_HAS_TEAMS_HAS_PLAYERS {
        int team_id PK
        int season_id PK
        int player_id PK
    }
```

The two statistics tables hold 23 and 20 columns; the diagram shows the ones the queries use.

| Table | Rows |
|---|---|
| `Season` | 7 |
| `Team` | 13 (12 teams and the entry for a tied match) |
| `Venue` | 19 |
| `Match` | 603 |
| `Player` | 518 |
| `Season_has_teams_has_players` | 1,233 |
| `Team_match_stats` | 1,206 |
| `Player_match_stats` | 14,719 |

## Run it

Needs Python 3, Java 17 and MySQL 8. The Gradle wrapper downloads Gradle 7.6.

1. MySQL must treat table names without case sensitivity. That is the default on macOS and Windows. On Linux, initialise the server with `lower_case_table_names=1`.

2. Set the connection values (see `.env.example`):

   ```bash
   export DB_USER=root
   export DB_PASS=your-password
   export DB_HOST=localhost
   export DB_PORT=3306
   export DB_NAME=pkl
   ```

3. Create and fill the database (about 15 seconds):

   ```bash
   pip install -r requirements.txt
   python create_database.py
   ```

4. Build and start the server:

   ```bash
   ./gradlew build
   ./gradlew appRun
   ```

5. Open <http://localhost:8080/dbms/index.jsp>.

To rebuild `Final_Dataset/` from the source, download the Kaggle dataset into `Dataset/` and step through `normalize_data.ipynb`.

## Key takeaways

- Most of the work in a data project is in the cleaning: the same team appears under several names, winners are stored as free text, and venues carry the city inside the name.
- Normalising flat exports into entities and relationships, with composite primary keys for the per-match statistics.
- Conditional aggregation (`COUNT(CASE WHEN ... END)`) answers several questions in one pass over the data.
- A self-join of the per-match team rows recovers both opponents of a match when the match table does not store them.
- Ranking in a subquery first, then computing rates only for the ranked rows.

## Limits

- The application shows results as tables. The charts and the win predictor that the project proposal planned are not in this code.
- The notebook is a working record, not a script: it was written for pandas 1.x, needs the raw Kaggle files, and two cells use variables that were defined interactively.
- Table names are written in mixed case, so a case-sensitive MySQL server (the Linux default) rejects the queries.
- The toss winner and match winner columns hold team ids without a foreign key constraint.
- `create_database.py` inserts row by row and expects that the `pkl` database does not exist yet: drop it before running the script again.
- The only automated test is a placeholder.
