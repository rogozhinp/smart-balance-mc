package config

import "os"

type ServiceRoute struct {
	PathPrefix string
	TargetURL  string
}

type Config struct {
	Port              string
	Routes            []ServiceRoute
	ClientDataService string
	ScenarioEngine    string
	AIAgentService    string
	OpenAPISpecsDir   string
}

func Load() Config {
	clientDataURL := getEnv("CLIENT_DATA_SERVICE_URL", "http://localhost:8081")
	scenarioURL := getEnv("SCENARIO_ENGINE_URL", "http://localhost:8082")
	aiAgentURL := getEnv("AI_AGENT_SERVICE_URL", "http://localhost:8083")

	return Config{
		Port: getEnv("HTTP_PORT", "8080"),
		Routes: []ServiceRoute{
			{PathPrefix: "/api/auth", TargetURL: getEnv("AUTH_SERVICE_URL", "http://localhost:8080")},
			{PathPrefix: "/api/clients", TargetURL: clientDataURL},
			{PathPrefix: "/api/scenarios", TargetURL: scenarioURL},
			{PathPrefix: "/api/offers", TargetURL: aiAgentURL},
			{PathPrefix: "/api/notifications", TargetURL: getEnv("NOTIFICATION_SERVICE_URL", "http://localhost:8084")},
		},
		ClientDataService: clientDataURL,
		ScenarioEngine:    scenarioURL,
		AIAgentService:    aiAgentURL,
		OpenAPISpecsDir:   getEnv("OPENAPI_SPECS_DIR", "../infrastructure/openapi"),
	}
}

func getEnv(key, defaultVal string) string {
	if val := os.Getenv(key); val != "" {
		return val
	}
	return defaultVal
}
