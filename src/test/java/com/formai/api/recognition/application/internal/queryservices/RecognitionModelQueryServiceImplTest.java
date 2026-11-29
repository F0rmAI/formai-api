package com.formai.api.recognition.application.internal.queryservices;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.queries.GetRecognitionModelQuery;
import com.formai.api.recognition.domain.repositories.RecognitionModelRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
/**
 * RecognitionModelQueryServiceImplTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognitionModelQueryServiceImplTest {
    @Mock RecognitionModelRepository repository;
    @InjectMocks RecognitionModelQueryServiceImpl service;

    @Test
    void returnsExisting() {
        var value = model();
        var id = value.getId();
        when(repository.findById(RecognitionModel.DEFAULT_ID)).thenReturn(Optional.of(value));
        assertThat(service.handle(new GetRecognitionModelQuery(id))).containsSame(value);
    }

    @Test
    void returnsEmptyForMissing() {
        assertThat(service.handle(new GetRecognitionModelQuery(RecognitionModel.DEFAULT_ID)))
                .isEmpty();
    }
}
