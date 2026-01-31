package com.autopost

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class AutoPostApplication

fun main(args: Array<String>) {
    runApplication<AutoPostApplication>(*args)
}
