FROM golang:latest AS build
WORKDIR /app
COPY go.mod go.sum ./
RUN go mod download
COPY . .
RUN CGO_ENABLED=0 go build -o /ai-agent-service ./cmd

FROM gcr.io/distroless/static-debian12
COPY --from=build /ai-agent-service /ai-agent-service
EXPOSE 8083
ENTRYPOINT ["/ai-agent-service"]
