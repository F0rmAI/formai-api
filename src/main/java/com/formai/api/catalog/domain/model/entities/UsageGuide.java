package com.formai.api.catalog.domain.model.entities;

import com.formai.api.catalog.domain.model.valueobjects.CommonMistake;
import com.formai.api.catalog.domain.model.valueobjects.GuideAnimation;
import com.formai.api.catalog.domain.model.valueobjects.KeyStep;
import com.formai.api.catalog.domain.model.valueobjects.ReviewDecision;

import java.util.List;

/**
 * UsageGuide for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public class UsageGuide {
    private GuideAnimation animation;
    private List<KeyStep> keySteps;
    private List<CommonMistake> commonMistakes;
    private ReviewDecision review;

    public UsageGuide() {}

    public UsageGuide(
            GuideAnimation animation, List<KeyStep> keySteps, List<CommonMistake> mistakes) {
        this.animation = animation;
        this.keySteps = List.copyOf(keySteps);
        this.commonMistakes = List.copyOf(mistakes);
    }

    public boolean isReviewed() {
        return review != null;
    }

    public boolean isComplete() {
        return animation != null
                && animation.seconds() <= 30
                && keySteps != null
                && keySteps.size() >= 1
                && keySteps.size() <= 4
                && commonMistakes != null
                && commonMistakes.size() >= 1
                && commonMistakes.size() <= 2;
    }

    public GuideAnimation getAnimation() {
        return animation;
    }

    public void setAnimation(GuideAnimation value) {
        this.animation = value;
    }

    public List<KeyStep> getKeySteps() {
        return keySteps;
    }

    public void setKeySteps(List<KeyStep> value) {
        this.keySteps = value;
    }

    public List<CommonMistake> getCommonMistakes() {
        return commonMistakes;
    }

    public void setCommonMistakes(List<CommonMistake> value) {
        this.commonMistakes = value;
    }

    public ReviewDecision getReview() {
        return review;
    }

    public void setReview(ReviewDecision value) {
        this.review = value;
    }
}
