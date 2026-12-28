(import moi moi/view moi/json (open app/model) (open app/printers) (open app/radio))
(defn expect [actual target]
  (unless (equal? actual target) (error 'transport (format "Got ~a, expected ~a" actual target))))
(defn single [thunk] (call-with-values thunk (fn [x & rest] x)))
(defn issue [s e]
  (let [t (update s e)] (single (fn [] (radio-request t t.request)))))
(defn event [s e] (single (fn [] (radio-event s e))))
(defn reply [s data]
  (event s (list :service-reply :kitty (v (reading) 0) :done (string->utf8 (json/stringify data)))))
(defn tick [s] (event s '(timer pump 0)))
(def mac "00:00:00:00:00:05")
(def svc "0000ae30-0000-1000-8000-00805f9b34fb")
(defn note [s pause]
  (event s (list :native-service :kitty "value" (json/stringify
        (vector svc cat-notify (if pause '#(81 120 174 1 1 0 16 112 255) '#(81 120 174 1 1 0 0 0 255)))))))
(defn verify-cat []
  (let* [start (fold-left update initial '((printer) (profile "Kitty")))
      found (reply (issue start '(scan)) (vector (vector mac "GB03-12" #f -51) (vector "00:00:00:00:00:04" "speaker" #f -57)))
      pick (update found (list :confirm-device (car found.devices)))
      linking (issue pick (list :connect mac))
      sub (reply linking (vector (vector svc (vector (vector cat-write 4) (vector cat-notify 16)))))]
    (expect (length found.devices) 1)
    (expect (v (reading) 1) "ble/subscribe!")
    (expect sub.address "")
    (let* [s (reply sub '#()) p (update s '(preview)) sending (tick (tick (issue p '(print))))
        id (v (reading) 0) first (v (reading) 2) held (tick (reply (note sending #t) '#()))]
      (expect s.address mac)
      (expect (bytevector-u8-ref first 9) 18)
      (expect id (v (reading) 0))
      (expect (v (reading) 1) "ble/write!")
      (let loop [t (tick (note held #f)) n 20]
        (let* [chunk (bytevector-length (v (reading) 2)) bytes (+ n chunk) before (v (reading) 0)
            next (reply t '#()) u (if (= before (v (reading) 0)) (tick next) next)]
          (expect (<= 1 chunk 20) #t)
          (if u.sent
            (begin (expect bytes 4601) (expect u.sent 1)
              (expect (length u.history) 1)
              (expect (Studio-address (event u '(native-service kitty "disconnected" "lost"))) ""))
            (if (> bytes 4601) (error 'test "extra writes") (loop u bytes))))))))
(defn verify-tape []
  (let* [pt (fold-left update initial '((printer) (profile "PT-P750W") (apply-stock) (lan "192.168.3.15")))
      probing (issue pt '(wifi)) probe (v (reading) 2) s (reply probing '#())
      writing (tick (tick (issue (update s '(preview)) '(print)))) data (v (reading) 2)
      seq (v (reading) 0) failure (event writing (list :service-reply :os seq :timeout #vu8()))]
    (expect probe #vu8(192 168 3 15))
    (expect (bytevector-u8-ref data 115) 12)
    (expect (bytevector-u8-ref data (- (bytevector-length data) 1)) 26)
    (expect failure.history '())
    (expect failure.address "")
    (expect (Studio-sent (tick failure)) #f)
    (expect (v (reading) 0) seq)))

(defevent next [s event]
  (on :start [] => (moi/with-effects s (moi/after :run .1)))
  (on :timer [:run _]
    => (verify-cat) (verify-tape) (moi/log-line "PASS transport") :done)
  (else => s))
(view/run :run next (fn [s] (view/label :info "Simulated transfers")))
