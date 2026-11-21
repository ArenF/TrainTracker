
import {onRequest} from "firebase-functions/v2/https";
import type {TrainRow} from "../types/train";
import {getDatabase} from "firebase-admin/database";

interface SeoulApiResponse {
  errorMessage?: {
    status?: number;
    code?: string;
    message?: string;
    link?: string;
    developerMessage?: string;
    total?: number;
  };
  realtimePositionList?: TrainRow[];
}

/**
 * 서울시 실시간 열차 데이터를 수집하고 Firebase RTDB에 저장한다.
 */
export async function fetchAndSaveTrainData() {
  const apiKey = process.env.SEOUL_API_KEY;

  if (!apiKey) {
    throw new Error("서울시 API 인증키가 없습니다.");
  }

  const url = `http://swopenAPI.seoul.go.kr/api/subway/${apiKey}/json/realtimePosition/0/50/2호선`;

  const apiResponse = await fetch(url);

  if (!apiResponse.ok) {
    throw new Error("서울시 API 요청에 실패했습니다.");
  }

  const result = await apiResponse.json() as SeoulApiResponse;

  console.log("서울시 API 원본 응답:", result);

  const errorMeta = result.errorMessage;

  // 운행 데이터가 없는 경우
  if (errorMeta?.code === "INFO-200") {
    const db = getDatabase();
    const updatedAt = Date.now();

    await db.ref().update({
      "trains": [],
      "metadata/updatedAt": updatedAt,
      "metadata/trainCount": 0,
    });

    console.log("운행 데이터 없음: 빈 배열 저장 완료");

    return {
      trains: [],
      trainCount: 0,
      updatedAt,
    };
  }

  if (
    !errorMeta ||
    (errorMeta.status !== 200) ||
    (errorMeta.code !== "INFO-000")) {
    throw new Error(
      errorMeta?.message ?? "서울시 API 응답 오류"
    );
  }

  if (!Array.isArray(result.realtimePositionList)) {
    throw new Error("열차 데이터 형식이 올바르지 않습니다.");
  }

  // 데이터 가공
  const rows = result.realtimePositionList;

  const trains = rows.map((row) => {
    return {
      trainNo: row.trainNo,
      statnNm: row.statnNm,
      updnLine: Number(row.updnLine),
      trainSttus: Number(row.trainSttus),
      statnTnm: row.statnTnm,
      recptnDt: row.recptnDt,
    };
  });

  // RTDB 저장
  const db = getDatabase();

  const updatedAt = Date.now();
  const trainCount = trains.length;

  await db.ref().update({
    trains,
    "metadata/updatedAt": updatedAt,
    "metadata/trainCount": trainCount,
  });

  console.log("열차 데이터 저장 완료:", trainCount);

  return {
    trains,
    trainCount,
    updatedAt,
  };
}

// HTTP 테스트 함수
export const testFetchTrainData = onRequest(
  {
    region: "asia-southeast1",
    secrets: ["SEOUL_API_KEY"],
  },
  async (_request, response) => {
    try {
      const result = await fetchAndSaveTrainData();

      response.status(200).json({
        data: {
          trains: result.trains,
          trainCount: result.trainCount,
        },
        error: null,
      });
    } catch (error) {
      console.error("수집 오류:", error);

      response.status(500).json({
        data: null,
        error: {
          code: "INTERNAL_SERVER_ERROR",
          message: "서버 내부 오류가 발생했습니다.",
        },
      });
    }
  }
);
