package io.github.sp1r1n.testrail.models;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Request body for the bulk endpoints ({@code add_results}, {@code add_results_for_cases}),
 * which expect the results wrapped in a {@code results} array.
 */
public class ResultBody {

    public List<Result> results = new ArrayList<>();

    public ResultBody() {
        // Required by Gson.
    }

    public ResultBody(Collection<Result> results) {
        this.results = new ArrayList<>(results);
    }
}
