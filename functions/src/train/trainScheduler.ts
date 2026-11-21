import {onSchedule} from "firebase-functions/v2/scheduler";
import {fetchAndSaveTrainData} from "./trainData";

export const syncRealtimeTrainData = onSchedule(
  {
    schedule: "every 1 minutes",
    region: "asia-southeast1",
    secrets: ["SEOUL_API_KEY"],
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
