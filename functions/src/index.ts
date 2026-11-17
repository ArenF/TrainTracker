import { initializeApp } from "firebase-admin/app";

initializeApp({
    databaseURL: "https://traintracker-cd74e-default-rtdb.asia-southeast1.firebasedatabase.app/"
})

export { testFetchTrainData } from "./train/trainData";

