export interface SeoulArrivalRow {
  subwayId: string;
  statnNm: string;
  updnLine: string;
  btrainNo: string;
  bstatnNm: string;
  arvlMsg2: string;
  barvlDt: string;
  lstcarAt: string;
}

export interface ArrivalRow {
  subwayId: string;
  statnNm: string;
  updnLine: number;
  trainNo: string;
  bstatnNm: string;
  arvlMsg2: string;
  barvlDt: number;
  lstcarAt: number;
}

export interface SeoulArrivalResponse {
  errorMessage: {
    status: number;
    code: string;
    message: string;
    total: number;
  };
  realtimeArrivalList: SeoulArrivalRow[];
}
