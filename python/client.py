import socket
import json


class JavaClient:

    def __init__(self, host="127.0.0.1", port=5000):
        self.socket = socket.create_connection((host, port))

        self.reader = self.socket.makefile(
            "r", encoding="utf-8"
        )

    def send(self, data):
        message = json.dumps(data) + "\n"

        self.socket.sendall(message.encode("utf-8"))

    def receive(self):
        line = self.reader.readline()

        if not line:
            raise ConnectionError("Java закрыла соединение")

        return json.loads(line)

    def close(self):
        self.reader.close()
        self.socket.close()


client = JavaClient()

try:
    while True:
        

        print("\033[H\033[J", end="")
        client.send({"action":"up"})
        print(client.receive())

finally:
    client.close()