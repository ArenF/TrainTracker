export interface TrainRow {
  trainNo: string;
  statnNm: string;
  updnLine: string;
  trainSttus: string;
  statnTnm: string;
  recptnDt: string;
}

export interface SeoulTrainResponse {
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
