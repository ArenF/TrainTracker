import {initializeApp} from "firebase-admin/app";
import {setGlobalOptions} from "firebase-functions";


initializeApp({
  databaseURL: "https://traintracker-cd74e-default-rtdb.asia-southeast1.firebasedatabase.app/",
});

setGlobalOptions({maxInstances: 1});

export {testFetchTrainData} from "./train/trainData";
export {testFetchAllTrainData} from "./train/trainData";
export {syncRealtimeTrainData} from "./train/trainScheduler";
export {testFetchArrivalData} from "./arrival/arrivalData";
export {syncRealtimeArrivalData} from "./arrival/arrivalScheduler";
