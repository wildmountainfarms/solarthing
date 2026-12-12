package me.retrodaredevil.solarthing.server.graphql;

import graphql.ExceptionWhileDataFetching;
import graphql.execution.DataFetcherExceptionHandler;
import graphql.execution.DataFetcherExceptionHandlerParameters;
import graphql.execution.DataFetcherExceptionHandlerResult;
import graphql.execution.ResultPath;
import graphql.language.SourceLocation;
import me.retrodaredevil.solarthing.server.exceptions.DatabaseException;
import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;

@NullMarked
public class SolarThingExceptionHandler implements DataFetcherExceptionHandler {
	private static final Logger LOGGER = LoggerFactory.getLogger(SolarThingExceptionHandler.class);

	/*
	It's worth nothing that SimpleDataFetcherExceptionHandler appends a "notprivacysafe." in front of the full class name for the logger.
	We aren't going to do that here, as there's no private information, but it's just worth noting the difference here.
	 */

	@Override
	public CompletableFuture<DataFetcherExceptionHandlerResult> handleException(DataFetcherExceptionHandlerParameters handlerParameters) {
		return CompletableFuture.supplyAsync(() -> {
			Throwable exception = handlerParameters.getException();
			SourceLocation sourceLocation = handlerParameters.getSourceLocation();
			ResultPath path = handlerParameters.getPath();

			if (exception instanceof DatabaseException) { // this is the most common exception, usually caused by a timeout
				LOGGER.info("Got database exception", exception);
			} else {
				LOGGER.warn("Got uncommon exception", exception);
			}

			ExceptionWhileDataFetching error = new ExceptionWhileDataFetching(path, exception, sourceLocation);
			return DataFetcherExceptionHandlerResult.newResult().error(error).build();
		});
	}
}
