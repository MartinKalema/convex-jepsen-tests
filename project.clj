(defproject io.jepsen/convex "0.1.0-SNAPSHOT"
  :description "Jepsen tests for self-hosted Convex clusters"
  :url "https://github.com/MartinKalema/convex-jepsen-tests"
  :license {:name "EPL-2.0 OR GPL-2.0-or-later WITH Classpath-exception-2.0"
            :url "https://www.eclipse.org/legal/epl-2.0/"}
  :dependencies [[org.clojure/clojure "1.12.0"]
                 [jepsen "0.3.10"]
                 [cheshire "5.13.0"]]
  :main jepsen.convex.cli
  :jvm-opts ["-Djava.awt.headless=true"
             "-server"]
  :repl-options {:init-ns jepsen.convex.cli})
