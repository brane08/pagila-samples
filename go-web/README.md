# go-web

Minimal Gin HTTP service. Single endpoint: `GET /ping` → `{"message":"pong"}`.

```bash
go run . -http            # port 7089
go run . -http -port 9000
go test ./...
```
