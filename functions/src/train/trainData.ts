import { setGlobalOptions } from "firebase-functions";
import { onRequest } from "firebase-functions/v2/https";
import type { TrainRow } from "../types/train"
import { getDatabase } from "firebase-admin/database";

setGlobalOptions({maxInstances: 1});

export const testFetchTrainData = onRequest(
  {region: "asia-southeast1",
    secrets: ["SEOUL_API_KEY"]
  },
  async (request, response) => {
    try{
        const apiKey = process.env.SEOUL_API_KEY;

        if(!apiKey){
            response.status(500).json({
                data:null,
                error: {
                    code: "MISSING_API_KEY",
                    message: "API인증키가 설정되지 않았습니다."
                }
            });
            return;
        }

        const url = `http://swopenAPI.seoul.go.kr/api/subway/${apiKey}/json/realtimePosition/0/50/2호선`;
        const apiResponse = await fetch(url);
        
        if(!apiResponse.ok){
            response.status(502).json({ 
                data: null,
                error: {
                    code: "SEOUL_API_ERROR",
                    message: "서울 실시간 지하철 위치 API 요청에 실패했습니다."
                }
            });
            return;
        }
        
        // 데이터 수집, 가공
        const result = await apiResponse.json();

        console.log("서울시 API 원본 응답:", result);

        const rows = (result.realtimePositionList ?? []) as TrainRow[];
        const trains = rows.map((row) => {
            return {
                trainNo: row.trainNo,
                statnNm:row.statnNm,
                updnLine:Number(row.updnLine),
                trainSttus:Number(row.trainSttus),
                statnTnm:row.statnTnm,
                recptnDt:row.recptnDt
            };
        })

        const db = getDatabase();

        const updatedAt = Date.now();
        const trainCount = trains.length;

        await db.ref().update({
            trains,
            "metadata/updatedAt" : updatedAt,
            "metadata/trainCount" : trainCount
        });

        console.log(trains);

        response.status(200).json({
            data: {
                trains,
                trainCount// api에서 받아온 열차의 개수
            },
            error: null
        }); 
    }catch(error){
        console.error("수집 오류: ", error);
        response.status(500).json({
            data:null,
            error : {
                code:"INTERNAL_SERVER_ERROR",
                message:"서버 내부 오류가 발생했습니다."
            }
        });
    }
  }
);