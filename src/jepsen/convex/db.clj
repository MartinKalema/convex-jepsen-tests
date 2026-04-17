(ns jepsen.convex.db
  "Database lifecycle automation for Convex clusters."
  (:require [clojure.tools.logging :refer [info]]
            [jepsen [db :as db]]))

(defrecord ConvexDB []
  db/DB
  (setup! [_this test node]
    (info "Convex DB setup not implemented yet"
          {:test (:name test)
           :node node}))

  (teardown! [_this test node]
    (info "Convex DB teardown not implemented yet"
          {:test (:name test)
           :node node}))

  db/LogFiles
  (log-files [_this _test _node]
    []))

(defn db
  "Constructs the Convex DB adapter."
  [_opts]
  (->ConvexDB))

