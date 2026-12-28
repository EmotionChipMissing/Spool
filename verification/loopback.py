"""Private sink for stream.moi. Start first, verify READY, then launch the harness."""
from socket import socket
with socket() as listener:
    listener.bind(('127.0.0.1',9100))
    listener.listen()
    listener.settimeout(45)
    print("READY",flush=True)
    for count in (0,32768):
        conn,_=listener.accept()
        with conn:
            conn.settimeout(8)
            data=b""
            while len(data)<=count:
                part=conn.recv(2048)
                if not part: break
                data+=part
            assert data==b'*'*count
    print("PASS exact stream",flush=True)
