from collections import defaultdict
from datetime import datetime, timedelta

from fastapi import APIRouter, Depends
from sqlalchemy.orm import Session

from app.core.db import get_db
from app.core.deps import get_current_user
from app.models.call import Call, CallStatus
from app.models.user import User
from app.schemas.dashboard import DashboardSummary, SentimentTrendPoint

router = APIRouter(prefix="/dashboard", tags=["dashboard"])


@router.get("/summary", response_model=DashboardSummary)
def get_summary(db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    """
    Feeds the Android Dashboard screen: Total Calls, Average Sales Score,
    Sentiment Trend, Weekly Improvement.
    """
    calls = (
        db.query(Call)
        .filter(Call.user_id == user.id, Call.status == CallStatus.complete)
        .order_by(Call.created_at)
        .all()
    )

    total_calls = len(calls)
    scores = [c.score for c in calls if c.score is not None]
    average_score = round(sum(scores) / len(scores), 1) if scores else 0.0

    # Sentiment trend grouped by day
    by_day: dict[str, dict[str, int]] = defaultdict(
        lambda: {"positive": 0, "neutral": 0, "negative": 0}
    )
    for c in calls:
        day = c.created_at.strftime("%Y-%m-%d")
        key = (c.sentiment or "Neutral").lower()
        if key in by_day[day]:
            by_day[day][key] += 1

    sentiment_trend = [
        SentimentTrendPoint(date=day, **counts) for day, counts in sorted(by_day.items())
    ]

    # Weekly improvement: avg score this week vs. avg score previous week
    now = datetime.utcnow()
    this_week_start = now - timedelta(days=7)
    last_week_start = now - timedelta(days=14)

    this_week_scores = [
        c.score for c in calls if c.score is not None and c.created_at >= this_week_start
    ]
    last_week_scores = [
        c.score
        for c in calls
        if c.score is not None and last_week_start <= c.created_at < this_week_start
    ]

    this_week_avg = sum(this_week_scores) / len(this_week_scores) if this_week_scores else 0
    last_week_avg = sum(last_week_scores) / len(last_week_scores) if last_week_scores else 0

    weekly_improvement = (
        round(((this_week_avg - last_week_avg) / last_week_avg) * 100, 1)
        if last_week_avg
        else 0.0
    )

    return DashboardSummary(
        total_calls=total_calls,
        average_sales_score=average_score,
        sentiment_trend=sentiment_trend,
        weekly_improvement=weekly_improvement,
    )
