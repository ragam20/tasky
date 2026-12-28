## Overview

Tasky is a Todo application. User can create daily task, set reminder, and analytics.


## Project Structure

```md
├─src
│ ├─common
│ ├─core
│ ├─features
│ │ ├─featureA
│ │ ├─feature<...>
```

`common`: 

This dir contains: 
- `views/`: costume views
- `utils/`: utility
- `base/`: such as abstration viewmodel, activity, and etc.

`core`:

This dir contains:
- `database/`: local database
- `api/`: api service (if exist)
- `di/`: Dependency innjection for `core/`

inside `database/`: 
- `entity/`
- `converter/`
- `data/`: localdatasource
- `repository/`

`features/`:

This dir contains feature application. Each `feature/` should has:
- `Mapper.kt`: mapper the entity to feature model.
- `di`: Dependency injection (service layer).
- `model/`: feature model.
- `service/`: FeatureService{}
- `presentation/`: viewmodel, activity, fragment, and etc. 


# Important Constraints

- Do not install unnecessary dependencies
- Do not modify unrelated files
- Keep code simple and maintainable
- Prefer explicit code over magic abstractions
- Use context timeout for external resources
- Do not implement testing until I need that
