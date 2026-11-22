import {onSchedule} from "firebase-functions/v2/scheduler";
import {fetchAndSaveArrivalData} from "./arrivalData";

export const syncRealtimeArrivalData = onSchedule({
  schedule: "every 1 minutes",
  region: "asia-southeast1",
  secrets: ["SEOUL_API_KEY"],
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
