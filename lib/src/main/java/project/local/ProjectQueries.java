package project.local;

/**
 * This Class Contains all the Queries which will be sent to DBConnector to
 * fetch results from the Pro Kabaddi League database (pkl) according to the
 * call made in index.jsp.
 * 
 * 
 * @return SQL Query String
 */

public class ProjectQueries {

        /**
         * Raid success rate of the ten players who attempted the most raids.
         *
         * The inner query ranks players by their total number of raids over all
         * seasons and keeps the first ten. The outer query joins those players with
         * "Player" and returns successful raids divided by total raids as a percentage.
         *
         * @return SQL Query String
         */
        public String query1() {
                return """
                SELECT player_name,
                ROUND(SUM(Player_successful_raids)/SUM(player_total_number_of_raids) * 100, 2) AS Raider_success_rate
                FROM player_match_stats
                JOIN Player ON player.player_id = player_match_stats.player_id
                        WHERE player_match_stats.player_id in
                                (SELECT player_id
                                FROM
                                 (SELECT player_id,
                                  SUM(player_total_number_of_raids) AS total_raids
                                        FROM player_match_stats
                                         GROUP BY player_id
                                        ORDER BY Total_raids DESC
                                        LIMIT 10) AS T)
                        GROUP BY player_match_stats.player_id ;
                                        """;
        }

        /**
         * Scoring profile of each season.
         *
         * Joins "Team_match_stats", "Match" and "Season" and returns, for every season,
         * the average and the highest raid points, tackle points and total score that
         * a team made in one match.
         *
         * @return SQL Query String
         */
        public String query2() {
                return """
                SELECT season_name,
                        ROUND(AVG(total_raid_points), 0) AS Average_Raid_points,
                        MAX(total_raid_points) AS Maximum_raid_points_in_a_match,
                        ROUND(AVG(total_tackle_points), 0) AS Average_Tackle_Points,
                        MAX(total_tackle_points) AS Maximum_tackle_points_in_a_match,
                        ROUND(AVG(score), 0) AS Average_Total_Points,
                        MAX(score) AS Maximum_total_points_in_a_match
                FROM team_match_stats AS TMS
                JOIN pkl.match AS M ON TMS.match_id = M.match_id
                JOIN season AS S ON M.season_id = S.season_id
                GROUP BY M.season_id;

                                """;
        }

        /**
         * Win percentage of each team at home, at neutral venues and away.
         *
         * The two rows that every match has in "Team_match_stats" are joined with each
         * other to get both teams of the match. The venue is then classified through
         * "Venue.team_id": home for the team the venue belongs to, away for its
         * opponent, and neutral when the venue belongs to neither team. Conditional
         * counts give matches played and won for each of the three cases.
         *
         * @return SQL Query String
         */
        public String query3() {
                return """
                        SELECT team_name,
                        ROUND(Numeber_of_home_matches_won/Total_home_matches * 100, 2) AS win_percent_home,
                        ROUND(number_of_neutral_matches_won/Total_neutral_matches * 100, 2) win_percent_neutral,
                        ROUND(Number_of_away_matches_won/Total_away_matches * 100, 2) win_percent_away
                 FROM
                   (SELECT team_id,
                           COUNT(CASE
                                     WHEN team_id = venue_type
                                          AND team_id = match_winner_id THEN 1
                                 END) AS Numeber_of_home_matches_won,
                           COUNT(CASE
                                     WHEN team_id = venue_type THEN 1
                                 END) AS Total_home_matches,
                           COUNT(CASE
                                     WHEN venue_type='Neutral'
                                          AND team_id = match_winner_id THEN 1
                                 END) AS number_of_neutral_matches_won,
                           COUNT(CASE
                                     WHEN venue_type='Neutral' THEN 1
                                 END) Total_neutral_matches,
                           COUNT(CASE
                                     WHEN team_id != venue_type
                                          AND venue_type!='Neutral'
                                          AND team_id = match_winner_id THEN 1
                                 END) Number_of_away_matches_won,
                           COUNT(CASE
                                     WHEN team_id != venue_type
                                          AND venue_type!='Neutral' THEN 1
                                 END) Total_away_matches
                    FROM team_match_stats AS TMS3
                    JOIN
                      (SELECT M.match_id,
                              match_winner_id,
                              team_1,
                              team_2,
                              CASE
                                  WHEN team_1 = v.team_id THEN team_1
                                  WHEN team_2 = v.team_id THEN team_2
                                  ELSE 'Neutral'
                              END AS venue_type
                       FROM pkl.match AS M
                       JOIN
                         (SELECT TMS.team_id AS team_1,
                                 TMS2.team_id AS team_2,
                                 TMS.match_id
                          FROM team_match_stats AS TMS
                          JOIN
                            (SELECT *
                             FROM team_match_stats AS T1
                             ORDER BY team_id DESC) AS TMS2 ON TMS.match_id = TMS2.match_id
                          AND TMS.team_id <> TMS2.team_id
                          AND TMS.team_id < TMS2.team_id) AS T ON M.match_id = T.match_id
                       JOIN venue AS V ON M.venue_id = V.venue_id) AS T3 ON T3.match_id = TMS3.match_id
                    GROUP BY tms3.team_id) AS T4
                 JOIN team ON T4.team_id = team.team_id;
                                """;
        }

        /**
         * Effect of the toss: win rate of each team in the matches where it won the
         * toss and in the matches where it did not.
         *
         * Joins "Team_match_stats", "Match" and "Team" and uses conditional counts on
         * "toss_winner_id" and "match_winner_id".
         *
         * @return SQL Query String
         */
        public String query4() {
                return """
                        SELECT team_name,
                        Round(COUNT(CASE
                                        WHEN TMS.team_id = match_winner_id
                                             AND TMS.team_id = toss_winner_id THEN 1
                                    END) / COUNT(CASE
                                                     WHEN TMS.team_id = toss_winner_id THEN 1
                                                 END)*100, 2) AS Win_rate_toss_won,
                        Round(COUNT(CASE
                                        WHEN TMS.team_id = match_winner_id
                                             AND TMS.team_id != toss_winner_id THEN 1
                                    END) /COUNT(CASE
                                                    WHEN TMS.team_id != toss_winner_id THEN 1
                                                END) *100, 2) AS Win_rate_toss_not_won
                 FROM team_match_stats AS TMS
                 JOIN pkl.match AS M ON TMS.match_id = M.match_id
                 JOIN team AS T ON TMS.team_id = T.team_id
                 GROUP BY TMS.team_id;
                                """;
        }

        /**
         * Tackle success rate of the ten players who attempted the most tackles.
         *
         * Same shape as query 1: the inner query keeps the ten players with the most
         * tackles, the outer query returns successful tackles divided by total tackles
         * as a percentage.
         *
         * @return SQL Query String
         */
        public String query5() {
                return """
                        SELECT player_name,
                        ROUND(SUM(player_successful_tackles)/SUM(player_total_number_of_tackles) * 100, 2) AS Tackle_success_rates
                 FROM player_match_stats
                 JOIN Player ON player.player_id = player_match_stats.player_id
                 WHERE player_match_stats.player_id in
                     (SELECT player_id
                      FROM
                        (SELECT player_id,
                                SUM(player_total_number_of_tackles) AS total_tackles
                         FROM player_match_stats
                         GROUP BY player_id
                         ORDER BY total_tackles DESC
                         LIMIT 10) AS T)
                 GROUP BY player_match_stats.player_id ;
                                """;
        }
}
