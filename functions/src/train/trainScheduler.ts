import {onSchedule} from "firebase-functions/v2/scheduler";
import {fetchAndSaveTrainData} from "./trainData";

export const syncRealtimeTrainData = onSchedule(
  {
    schedule: "*/2 0-1,5-23 * * *",
    region: "asia-southeast1",
    timeZone: "Asia/Seoul",
    secrets: ["SEOUL_API_KEY_02"],
  },
  async () => {
    try {
      const result = await fetchAndSaveTrainData();

      console.log("자동 수집 완료:", {
        trainCount: result.trainCount,
        trainUpdatedAt: result.trainUpdatedAt,
      });
    } catch (error) {
      console.error("자동 수집 실패:", error);
      throw error;
    }
  }
);
