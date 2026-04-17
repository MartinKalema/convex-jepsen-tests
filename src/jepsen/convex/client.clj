(ns jepsen.convex.client
  "System-specific Jepsen clients for Convex workloads."
  (:require [jepsen [client :as client]]
            [jepsen.convex.api :as api]))

(defrecord PlaceholderRegisterClient [node conn]
  client/Client
  (open! [this test node]
    (assoc this
           :node node
           :conn (api/connect test node)))

  (setup! [_this _test])

  (invoke! [_this _test op]
    ; We return :info instead of crashing the whole test harness so the suite
    ; can be scaffolded safely before the real Convex client is wired in.
    (assoc op
           :type :info
           :error [:not-implemented :convex-register-client]))

  (teardown! [_this _test])

  (close! [_this _test]))

(defn register-client
  "Factory for the first Convex workload client."
  []
  (->PlaceholderRegisterClient nil nil))

