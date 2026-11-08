import {setGlobalOptions} from "firebase-functions";
import {onRequest} from "firebase-functions/v2/https";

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

        const result = await apiResponse.json();

        const subwayData = result.realtimePosition;
        const trains = subwayData?.row ?? [];


        response.status(200).json({
            data: {
                trains,
                trainCount: trains.length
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