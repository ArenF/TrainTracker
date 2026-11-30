import {onRequest} from "firebase-functions/v2/https";
import type {
  ArrivalRow,
  SeoulArrivalResponse,
  SeoulArrivalRow,
} from "../types/arrival";
import {getDatabase} from "firebase-admin/database";

function mapDirection(value: string): number {
  if (value === "상행" || value === "내선") return 0;
  if (value === "하행" || value === "외선") return 1;

  throw new Error(`운행 방향을 알 수 없습니다. ${value}`);
}

const SUPPORTED_SUBWAY_IDS = new Set([
  "1001", "1002", "1003", "1004", "1005",
  "1006", "1007", "1008", "1009",
  "1063",
  "1075",
  "1077",
  "1065",
]);

async function fetchAndSaveArrivalDataFor(subwayIds: Set<string>) {
  const apiKey = process.env.SEOUL_API_KEY_01;
  if (!apiKey) {
    throw new Error("서울시 API 인증키가 없습니다.");
  }

  const url = `http://swopenAPI.seoul.go.kr/api/subway/${apiKey}/json/realtimeStationArrival/ALL`;

  const apiResponse = await fetch(url);

  if (!apiResponse.ok) {
    throw new Error("서울시 API 요청에 실패했습니다.");
  }

  const result = await apiResponse.json() as SeoulArrivalResponse;

  const errorMeta = result.errorMessage;

  if (errorMeta?. code === "INFO-200") {
    const db = getDatabase();
    const arrivalUpdatedAt = Date.now();

    await db.ref().update({
      "arrivals": {},
      "metadata/arrivalUpdatedAt": arrivalUpdatedAt,
      "metadata/arrivalCount": 0,
    });

    console.log("운행 데이터 없음: 빈 배열 저장 완료");
    return {
      arrivals: [],
      arrivalCount: 0,
      arrivalUpdatedAt,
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

  if (!Array.isArray(result.realtimeArrivalList)) {
    throw new Error("도착 데이터 형식이 올바르지 않습니다.");
  }

  const rows: SeoulArrivalRow[] = result.realtimeArrivalList ?? [];

  const supportedRows = rows.filter(
    (row) => subwayIds.has(row.subwayId)
  );

  const arrivals: ArrivalRow[] = supportedRows.map((row) => {
    return {
      subwayId: row.subwayId,
      statnNm: row.statnNm,
      updnLine: mapDirection(row.updnLine),
      trainNo: row.btrainNo,
      bstatnNm: row.bstatnNm,
      arvlMsg2: row.arvlMsg2,
      barvlDt: Number(row.barvlDt),
      lstcarAt: Number(row.lstcarAt),
    };
  });

  const db = getDatabase();

  const arrivalUpdatedAt = Date.now();
  const arrivalCount = arrivals.length;
  const arrivalsByLine = arrivals.reduce<Record<string, ArrivalRow[]>>(
    (grouped, arrival) => {
      (grouped[arrival.subwayId] ??= []).push(arrival);
      return grouped;
    },
    {}
  );

  await db.ref().update({
    "arrivals": arrivalsByLine,
    "metadata/arrivalUpdatedAt": arrivalUpdatedAt,
    "metadata/arrivalCount": arrivalCount,
  });

  console.log("도착 데이터 저장 완료:", arrivalCount);

  return {
    arrivals,
    arrivalCount,
    arrivalUpdatedAt,
  };
}

/** 현재 운영 수집 함수: 서울시 응답 중 2호선 도착 정보만 저장한다. */
export async function fetchAndSaveArrivalData() {
  return fetchAndSaveArrivalDataFor(new Set(["1002"]));
}

/** 전체 지원 노선 수집 확장용 함수. */
export async function fetchAndSaveAllArrivalData() {
  return fetchAndSaveArrivalDataFor(SUPPORTED_SUBWAY_IDS);
}

export const testFetchArrivalData = onRequest(
  {
    region: "asia-southeast1",
    secrets: ["SEOUL_API_KEY_01"],
  },
  async (_request, response) => {
    try {
      const result = await fetchAndSaveArrivalData();

      response.status(200).json({
        data: {
          arrivals: result.arrivals,
          arrivalCount: result.arrivalCount,
        },
        error: null,
      });
    } catch (error) {
      console.error("수집 오류: ", error);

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

export const testFetchAllArrivalData = onRequest(
  {
    region: "asia-southeast1",
    secrets: ["SEOUL_API_KEY_01"],
  },
  async (_request, response) => {
    try {
      const result = await fetchAndSaveAllArrivalData();

      response.status(200).json({
        data: {
          arrivals: result.arrivals,
          arrivalCount: result.arrivalCount,
        },
        error: null,
      });
    } catch (error) {
      console.error("전체 노선 도착 정보 수집 오류:", error);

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
