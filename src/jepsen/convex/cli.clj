(ns jepsen.convex.cli
  "Command-line entry point for Convex Jepsen tests."
  (:gen-class)
  (:require [clojure.string :as str]
            [jepsen [checker :as checker]
                    [cli :as cli]
                    [generator :as gen]
                    [os :as os]
                    [tests :as tests]]
            [jepsen.convex [db :as convex.db]
                           [nemesis :as convex.nemesis]]
            [jepsen.convex.workload [register :as register]]))

(def workloads
  {:none     (constantly tests/noop-test)
   :register register/workload})

(def standard-workloads
  "What `test-all` should run by default at this stage."
  [:none])

(def special-nemeses
  {:none #{}})

(defn parse-comma-kws
  "Parses comma-separated keywords from a CLI string."
  [spec]
  (->> (str/split spec #",")
       (remove #{""})
       (map keyword)
       set))

(defn parse-nemesis-spec
  "Expands special nemesis names."
  [spec]
  (->> (parse-comma-kws spec)
       (mapcat #(get special-nemeses % [%]))
       set))

(defn test-name
  "Constructs a readable test name."
  [opts]
  (str "convex "
       (name (:workload opts))
       (when-let [faults (seq (:nemesis opts))]
         (str " " (->> faults (map name) sort (str/join ","))))))

(defn convex-test
  "Constructs a single Convex Jepsen test map from parsed CLI options."
  [opts]
  (let [workload     ((workloads (:workload opts)) opts)
        nemesis      (convex.nemesis/package opts)
        checker-map  (cond-> {:stats      (checker/stats)
                              :exceptions (checker/unhandled-exceptions)}
                       (:checker workload)
                       (assoc :workload (:checker workload))

                       (:perf nemesis)
                       (assoc :perf (:perf nemesis)))
        phases       (cond-> []
                       (:generator workload)
                       (conj (->> (:generator workload)
                                  gen/clients))

                       (:generator nemesis)
                       (conj (->> (:generator nemesis)
                                  gen/nemesis))

                       (:final-generator nemesis)
                       (conj (:final-generator nemesis)))]
    (cond-> (merge tests/noop-test
                   opts
                   workload
                   {:name    (test-name opts)
                    :os      os/noop
                    :db      (convex.db/db opts)
                    :client  (:client workload)
                    :nemesis (:nemesis nemesis)
                    :checker (checker/compose checker-map)})
      (seq phases)
      (assoc :generator (apply gen/phases phases)))))

(def cli-opts
  [[nil "--existing-cluster"
    "Treat the target cluster as already provisioned externally."]

   [nil "--nemesis FAULTS"
    "Comma-separated faults to enable once Convex nemeses are implemented."
    :default  #{}
    :parse-fn parse-nemesis-spec]

   ["-w" "--workload NAME"
    "What workload should we run?"
    :default  :none
    :parse-fn keyword
    :validate [workloads (cli/one-of workloads)]]

   ["-r" "--rate HZ"
    "Approximate request rate in hz."
    :default  10
    :parse-fn read-string
    :validate [pos? "Must be a positive number."]]])

(defn all-tests
  "Constructs the default test matrix."
  [opts]
  (for [i (range (:test-count opts))
        workload standard-workloads]
    (convex-test (assoc opts
                        :workload workload
                        :test-index i))))

(defn -main
  "Handles command line arguments for running tests or serving results."
  [& args]
  (cli/run! (merge (cli/single-test-cmd {:test-fn  convex-test
                                         :opt-spec cli-opts})
                   (cli/test-all-cmd {:tests-fn all-tests
                                      :opt-spec (cli/without-defaults-for
                                                  [:workload]
                                                  cli-opts)})
                   (cli/serve-cmd))
            args))
