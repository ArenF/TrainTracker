import {onRequest} from "firebase-functions/v2/https";
import type {SeoulTrainResponse} from "../types/train";
import {getDatabase} from "firebase-admin/database";

export async function fetchAndSaveTrainData() {
  const apiKey = process.env.SEOUL_API_KEY_02;

  if (!apiKey) {
    throw new Error("서울시 API 인증키가 없습니다.");
  }

  const url = `http://swopenAPI.seoul.go.kr/api/subway/${apiKey}/json/realtimePosition/0/50/2호선`;

  const apiResponse = await fetch(url);

  if (!apiResponse.ok) {
    throw new Error("서울시 API 요청에 실패했습니다.");
  }

  const result = await apiResponse.json() as SeoulTrainResponse;

  const errorMeta = result.errorMessage;

  if (errorMeta?.code === "INFO-200") {
    const db = getDatabase();
    const trainUpdatedAt = Date.now();

    await db.ref().update({
      "trains": [],
      "metadata/trainUpdatedAt": trainUpdatedAt,
      "metadata/trainCount": 0,
    });

    console.log("운행 데이터 없음: 빈 배열 저장 완료");

    return {
      trains: [],
      trainCount: 0,
      trainUpdatedAt,
    };
  }

  if (
    !errorMeta ||
    errorMeta.status !== 200 ||
    errorMeta.code !== "INFO-000"
  ) {
    throw new Error(
      errorMeta?.message ?? "서울시 API 응답 오류"
    );
  }

  if (!Array.isArray(result.realtimePositionList)) {
    throw new Error("열차 데이터 형식이 올바르지 않습니다.");
  }

  const rows = result.realtimePositionList;

  const trains= rows.map((row) => {
    return {
      trainNo: row.trainNo,
      statnNm: row.statnNm,
      updnLine: Number(row.updnLine),
      trainSttus: Number(row.trainSttus),
      statnTnm: row.statnTnm,
      recptnDt: row.recptnDt,
    };
  });

  const db = getDatabase();

  const trainUpdatedAt = Date.now();
  const trainCount = trains.length;

  await db.ref().update({
    trains,
    "metadata/trainUpdatedAt": trainUpdatedAt,
    "metadata/trainCount": trainCount,
  });

  console.log("열차 데이터 저장 완료:", trainCount);

  return {
    trains,
    trainCount,
    trainUpdatedAt,
  };
}

export async function fetchAndSaveAllTrainData() {
  const apiKey = process.env.SEOUL_API_KEY_02;

  if (!apiKey) {
    throw new Error("서울시 API 인증키가 없습니다.");
  }

  const lines = [
    "1호선", "2호선", "3호선", "4호선", "5호선",
    "6호선", "7호선", "8호선", "9호선",
    "경의중앙선", "수인분당선", "신분당선", "공항철도",
  ];
  const rows: NonNullable<SeoulTrainResponse["realtimePositionList"]> = [];
  let successfulLineCount = 0;

  for (const line of lines) {
    const url = `http://swopenAPI.seoul.go.kr/api/subway/${apiKey}/json/realtimePosition/0/50/${encodeURIComponent(line)}`;

    try {
      const apiResponse = await fetch(url);
      if (!apiResponse.ok) {
        throw new Error(`HTTP ${apiResponse.status}`);
      }

      const result = await apiResponse.json() as SeoulTrainResponse;
      const errorMeta = result.errorMessage;

      if (errorMeta?.code === "INFO-200") {
        successfulLineCount++;
        continue;
      }

      if (
        !errorMeta ||
        errorMeta.status !== 200 ||
        errorMeta.code !== "INFO-000"
      ) {
        throw new Error(errorMeta?.message ?? "서울시 API 응답 오류");
      }

      if (!Array.isArray(result.realtimePositionList)) {
        throw new Error("열차 데이터 형식이 올바르지 않습니다.");
      }

      successfulLineCount++;
      rows.push(...result.realtimePositionList);
    } catch (error) {
      console.error(`${line} 열차 위치 조회 실패:`, error);
    }
  }

  if (successfulLineCount === 0) {
    throw new Error("모든 노선의 서울시 API 요청에 실패했습니다.");
  }

  const trains = rows.map((row) => ({
    trainNo: row.trainNo,
    statnNm: row.statnNm,
    updnLine: Number(row.updnLine),
    trainSttus: Number(row.trainSttus),
    statnTnm: row.statnTnm,
    recptnDt: row.recptnDt,
  }));

  const db = getDatabase();
  const trainUpdatedAt = Date.now();
  const trainCount = trains.length;

  await db.ref().update({
    "trainsAll": trains,
    "metadata/trainAllUpdatedAt": trainUpdatedAt,
    "metadata/trainAllCount": trainCount,
  });

  console.log("전체 노선 열차 데이터 저장 완료:", trainCount);

  return {trains, trainCount, trainUpdatedAt};
}

export const testFetchTrainData = onRequest(
  {
    region: "asia-southeast1",
    secrets: ["SEOUL_API_KEY_02"],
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

export const testFetchAllTrainData = onRequest(
  {
    region: "asia-southeast1",
    secrets: ["SEOUL_API_KEY_02"],
  },
  async (_request, response) => {
    try {
      const result = await fetchAndSaveAllTrainData();

      response.status(200).json({
        data: {
          trains: result.trains,
          trainCount: result.trainCount,
        },
        error: null,
      });
    } catch (error) {
      console.error("전체 노선 수집 오류:", error);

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
