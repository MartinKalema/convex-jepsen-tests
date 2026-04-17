(ns jepsen.convex.api
  "Convex API access layer.

  This namespace is the future home for direct JVM access to Convex or for a
  thin harness service client. Keeping it separate prevents the Jepsen client
  namespace from getting tangled up with transport details.")

(defn connect
  "Placeholder connection constructor."
  [test node]
  {:node node
   :test-name (:name test)})

