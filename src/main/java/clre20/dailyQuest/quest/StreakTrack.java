package clre20.dailyQuest.quest;

import clre20.dailyQuest.reward.RewardSet;

import java.time.LocalDate;
import java.util.Map;

/**
 * 連勝路線（streak.yml）。
 *
 * @param monthly 每月 1 號重新開始：路線位置只算這個月裡的連續天數
 */
public record StreakTrack(int length, boolean loop, int interval, RewardSet intervalReward,
                          Map<Integer, RewardSet> dayRewards, boolean monthly) {

    /** 連勝天數在路線上的位置（1 起算）；0＝還沒開始；STAY 模式超過長度回傳 -1（沒有路線獎勵）。 */
    public int position(int streak) {
        if (streak <= 0) {
            return 0;
        }
        if (streak <= length) {
            return streak;
        }
        return loop ? ((streak - 1) % length) + 1 : -1;
    }

    /** 連勝第 streak 天落在 day（epoch day）時的路線位置；每月模式只算這個月的天數。 */
    public int position(int streak, long day) {
        if (monthly && streak > 0) {
            streak = Math.min(streak, LocalDate.ofEpochDay(day).getDayOfMonth());
        }
        return position(streak);
    }

    /** 選單顯示用：目前走到的位置（每月模式換月後、連勝已中斷時回到 0）。 */
    public int displayPosition(int streak, long lastStreakDay, long today) {
        if (monthly) {
            if (streak <= 0 || lastStreakDay < today - 1) {
                return 0;
            }
            LocalDate last = LocalDate.ofEpochDay(lastStreakDay);
            LocalDate now = LocalDate.ofEpochDay(today);
            if (last.getYear() != now.getYear() || last.getMonthValue() != now.getMonthValue()) {
                return 0;
            }
            int p = position(streak, lastStreakDay);
            return p < 0 ? length : p;
        }
        return displayPosition(streak);
    }

    /** 選單顯示用：STAY 模式超過長度時停在最後一格。 */
    public int displayPosition(int streak) {
        int p = position(streak);
        return p < 0 ? length : p;
    }

    public RewardSet rewardAt(int position) {
        if (position <= 0) {
            return RewardSet.EMPTY;
        }
        RewardSet r = dayRewards.get(position);
        if (r != null) {
            return r;
        }
        if (interval > 0 && position % interval == 0) {
            return intervalReward;
        }
        return RewardSet.EMPTY;
    }
}
