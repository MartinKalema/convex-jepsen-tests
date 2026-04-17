(ns jepsen.convex.nemesis
  "Fault packaging for Convex tests."
  (:require [jepsen.nemesis :as nemesis]))

(def supported-faults
  #{:kill :pause :partition :clock})

(defn package
  "Constructs a Jepsen nemesis package for the given CLI opts.

  This starts intentionally strict: if faults are requested before we wire the
  real Convex cluster targets, we fail fast instead of pretending the test is
  running with faults."
  [opts]
  (let [faults (:nemesis opts)]
    (when (seq faults)
      (throw (ex-info "Convex nemesis package has not been implemented yet."
                      {:faults faults
                       :supported-faults supported-faults})))
    {:nemesis nemesis/noop}))

