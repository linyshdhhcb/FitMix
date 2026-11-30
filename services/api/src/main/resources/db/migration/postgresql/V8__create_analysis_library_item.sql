CREATE TABLE analysis_library_item (
    result_id UUID PRIMARY KEY REFERENCES analysis_result (id) ON DELETE CASCADE,
    saved_at TIMESTAMP WITH TIME ZONE NOT NULL
);
