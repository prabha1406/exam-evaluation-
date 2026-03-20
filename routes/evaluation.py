from fastapi import APIRouter
from models import (
    EvaluateRequest, AnswerEvaluation,
    BulkEvaluateRequest, BulkEvaluationResult
)
from services.gemini_service import (
    evaluate_mcq, evaluate_with_ai,
    generate_overall_feedback
)

router = APIRouter(prefix="/evaluate", tags=["Evaluation"])


@router.post("/single", response_model=AnswerEvaluation)
def evaluate_single(req: EvaluateRequest):
    """Evaluate a single answer"""
    if req.question_type == "MCQ":
        return evaluate_mcq(req)
    else:
        return evaluate_with_ai(req)


@router.post("/bulk", response_model=BulkEvaluationResult)
def evaluate_bulk(req: BulkEvaluateRequest):
    """Evaluate all answers for an exam attempt at once"""
    evaluations = []
    total_score = 0
    max_score = 0

    for answer in req.answers:
        if answer.question_type == "MCQ":
            result = evaluate_mcq(answer)
        else:
            result = evaluate_with_ai(answer)

        evaluations.append(result)
        total_score += result.marks_awarded
        max_score += result.max_marks

    passed = total_score >= req.passing_marks
    percentage = round((total_score / max_score) * 100, 1) if max_score > 0 else 0.0

    overall_feedback = generate_overall_feedback(
        req.student_name, req.exam_title,
        total_score, max_score, passed
    )

    return BulkEvaluationResult(
        total_score=total_score,
        max_score=max_score,
        percentage=percentage,
        passed=passed,
        overall_feedback=overall_feedback,
        evaluations=evaluations
    )
