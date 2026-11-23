import {onSchedule} from "firebase-functions/v2/scheduler";
import {fetchAndSaveArrivalData} from "./arrivalData";

export const syncRealtimeArrivalData = onSchedule({
  schedule: "*/2 0-1,5-23 * * *",
  region: "asia-southeast1",
  timeZone: "Asia/Seoul",
  secrets: ["SEOUL_API_KEY_01"],
},
async () => {
  try {
    const result = await fetchAndSaveArrivalData();

    console.log("자동 수집 완료:", {
      arrivalCount: result.arrivalCount,
      arrivalUpdatedAt: result.arrivalUpdatedAt,
    });
  } catch (error) {
    console.error("자동 수집 실패:", error);
    throw error;
  }
}
);
