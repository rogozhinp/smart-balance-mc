FROM golang:latest AS build
WORKDIR /app
COPY api-gateway/go.mod api-gateway/go.sum ./
RUN go mod download
COPY api-gateway/ .
RUN CGO_ENABLED=0 go build -o /api-gateway ./cmd

FROM gcr.io/distroless/static-debian12
COPY --from=build /api-gateway /api-gateway
COPY infrastructure/openapi /openapi
ENV OPENAPI_SPECS_DIR=/openapi
EXPOSE 8080
ENTRYPOINT ["/api-gateway"]
