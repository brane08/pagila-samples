package web

import (
	"log"
	"net/http"
	"strconv"

	"github.com/gin-gonic/gin"
)

func NewRouter() *gin.Engine {
	r := gin.Default()
	r.GET("/ping", func(c *gin.Context) {
		c.JSON(http.StatusOK, gin.H{
			"message": "pong",
		})
	})
	return r
}

func StartServer(port int) {
	log.Printf("Starting server on port %d", port)
	if err := NewRouter().Run(":" + strconv.Itoa(port)); err != nil {
		log.Fatalf("server failed: %v", err)
	}
}
