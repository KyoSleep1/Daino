package com.daino.app.config;

import org.springframework.stereotype.Component;

/**
 * The schema is intentionally created from schema.sql. Keeping this component preserves the bean
 * name used by older deployments without running migrations.
 */
@Component("databaseSchema")
public class DatabaseSchema {

}
