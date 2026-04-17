(ns jepsen.convex.workload.register
  "First Convex workload: linearizable registers."
  (:require [jepsen.convex.client :as client]
            [jepsen.tests.linearizable-register :as register]))

(defn workload
  "A wrapper around Jepsen's reusable linearizable register workload."
  [opts]
  (-> (register/test opts)
      (assoc :client (client/register-client))))

